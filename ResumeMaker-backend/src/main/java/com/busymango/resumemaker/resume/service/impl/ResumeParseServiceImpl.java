package com.busymango.resumemaker.resume.service.impl;

import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.manager.CosManager;
import com.busymango.resumemaker.resume.entity.Resume;
import com.busymango.resumemaker.resume.entity.ResumeModuleData;
import com.busymango.resumemaker.resume.entity.ResumeParseTask;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.mapper.ResumeMapper;
import com.busymango.resumemaker.resume.mapper.ResumeModuleDataMapper;
import com.busymango.resumemaker.resume.mapper.ResumeParseTaskMapper;
import com.busymango.resumemaker.resume.mapper.ResumeTemplateMapper;
import com.busymango.resumemaker.resume.service.ResumeParseService;
import com.busymango.resumemaker.resume.util.FileUtil;
import com.busymango.resumemaker.resume.util.ResumeParserUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class ResumeParseServiceImpl implements ResumeParseService {

    private final ResumeParseTaskMapper resumeParseTaskMapper;
    private final ResumeMapper resumeMapper;
    private final ResumeModuleDataMapper resumeModuleDataMapper;
    private final ResumeTemplateMapper resumeTemplateMapper;
    private final CosManager cosManager;
    private final StreamingChatLanguageModel streamingChatModel;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.parse.enabled:true}")
    private boolean aiEnabled;

    public ResumeParseServiceImpl(ResumeParseTaskMapper resumeParseTaskMapper,
                                   ResumeMapper resumeMapper,
                                   ResumeModuleDataMapper resumeModuleDataMapper,
                                   ResumeTemplateMapper resumeTemplateMapper,
                                   CosManager cosManager,
                                   StreamingChatLanguageModel streamingChatModel) {
        this.resumeParseTaskMapper = resumeParseTaskMapper;
        this.resumeMapper = resumeMapper;
        this.resumeModuleDataMapper = resumeModuleDataMapper;
        this.resumeTemplateMapper = resumeTemplateMapper;
        this.cosManager = cosManager;
        this.streamingChatModel = streamingChatModel;
    }

    @Override
    public ResumeParseTask uploadAndParse(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请上传文件");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || (!originalName.toLowerCase().endsWith(".pdf") && !originalName.toLowerCase().endsWith(".docx"))) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "仅支持PDF和DOCX格式");
        }

        ResumeParseTask task = new ResumeParseTask();
        task.setUserId(userId);
        task.setStatus("processing");

        File tempFile = null;
        try {
            // 1. 保存为临时文件
            String suffix = originalName.substring(originalName.lastIndexOf("."));
            tempFile = File.createTempFile("resume-upload-", suffix);
            file.transferTo(tempFile);

            // 2. 上传到 COS
            String cosKey = String.format("/resume/parse/%s/%s%s", userId, UUID.randomUUID(), suffix);
            cosManager.putObject(cosKey, tempFile);
            String fileUrl = cosManager.getObjectUrl(cosKey);
            task.setFileUrl(fileUrl);

            // 3. 提取文本
            String text = FileUtil.extractText(tempFile, originalName);

            // 4. 使用大模型整理简历内容（仅整理归类，不修改原文表述）
            String resultJson;
            if (aiEnabled) {
                resultJson = parseWithAi(text);
            } else {
                resultJson = ResumeParserUtil.parse(text);
            }

            task.setResultJson(resultJson);
            task.setStatus("completed");
        } catch (Exception e) {
            log.error("解析简历失败", e);
            task.setStatus("failed");
            try {
                task.setResultJson(objectMapper.writeValueAsString(
                        Map.of("error", e.getMessage() != null ? e.getMessage() : "未知错误")));
            } catch (Exception ex) {
                task.setResultJson("{\"error\":\"解析失败\"}");
            }
        } finally {
            // 清理临时文件
            if (tempFile != null && tempFile.exists()) {
                if (!tempFile.delete()) {
                    log.warn("临时文件删除失败: {}", tempFile.getAbsolutePath());
                }
            }
        }

        resumeParseTaskMapper.insert(task);
        return task;
    }

    @Override
    public ResumeParseTask getParseResult(Long id, Long userId) {
        ResumeParseTask task = resumeParseTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "解析任务不存在");
        }
        if (!task.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权查看此任务");
        }
        return task;
    }

    /**
     * 使用流式输出调用大模型整理简历文本，避免超时。
     * 仅做归类整理，不修改原始表述。失败时降级为规则解析。
     */
    private String parseWithAi(String text) {
        try {
            log.info("调用大模型（流式）整理简历内容，文本长度: {}", text.length());

            String systemPrompt = """
                    你是一个简历内容整理助手。你的任务是将用户提供的简历原始文本整理为结构化的格式。

                    严格要求：
                    1. 只做内容归类和格式整理，绝对不能修改、润色、删减或添加任何原始表述
                    2. 保持原文的每一个字、每一句话完全不变
                    3. 只是将内容归类到对应的模块中

                    请将简历内容整理为以下JSON格式输出（直接输出JSON，不要包裹在markdown代码块中）：
                    {
                      "basicInfo": {"name":"","phone":"","email":"","location":"","summary":""},
                      "education": [{"school":"","degree":"","major":"","startTime":"","endTime":""}],
                      "workExperience": [{"company":"","position":"","startTime":"","endTime":"","content":""}],
                      "projectExperience": [{"projectName":"","role":"","startTime":"","endTime":"","description":""}],
                      "skills": ["技能1","技能2"]
                    }

                    注意：
                    - 如果某个字段在原文中不存在，设为空字符串
                    - 如果某个模块没有内容，设为空数组
                    - 时间格式保持原文中的写法
                    - skills 是字符串数组，每个技能单独一项
                    """;

            List<ChatMessage> messages = List.of(
                    new SystemMessage(systemPrompt),
                    new UserMessage(text)
            );

            ChatRequest chatRequest = ChatRequest.builder()
                    .messages(messages)
                    .build();

            // 使用流式模型，通过 CompletableFuture 收集完整结果
            CompletableFuture<String> future = new CompletableFuture<>();
            StringBuilder sb = new StringBuilder();

            streamingChatModel.chat(chatRequest, new StreamingChatResponseHandler() {
                @Override
                public void onPartialResponse(String partialResponse) {
                    sb.append(partialResponse);
                }

                @Override
                public void onCompleteResponse(ChatResponse completeResponse) {
                    future.complete(sb.toString());
                }

                @Override
                public void onError(Throwable error) {
                    future.completeExceptionally(error);
                }
            });

            // 等待流式完成，最长5分钟
            String aiResult = future.get(5, TimeUnit.MINUTES);

            // 清理可能的 markdown 代码块包裹
            aiResult = aiResult.trim();
            if (aiResult.startsWith("```json")) {
                aiResult = aiResult.substring(7);
            } else if (aiResult.startsWith("```")) {
                aiResult = aiResult.substring(3);
            }
            if (aiResult.endsWith("```")) {
                aiResult = aiResult.substring(0, aiResult.length() - 3);
            }
            aiResult = aiResult.trim();

            // 验证是合法 JSON

            objectMapper.readTree(aiResult);
            log.info("大模型流式整理完成");
            return aiResult;
        } catch (Exception e) {
            log.warn("大模型整理失败，降级为规则解析: {}", e.getMessage());
            return ResumeParserUtil.parse(text);
        }
    }

    @Override
    @Transactional
    @SuppressWarnings("unchecked")
    public Long importParseResult(Long taskId, Long templateId, Long userId) {
        ResumeParseTask task = resumeParseTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "解析任务不存在");
        }
        if (!task.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权操作此任务");
        }
        if (!"completed".equalsIgnoreCase(task.getStatus())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "解析尚未完成");
        }

        // Create resume
        Resume resume = new Resume();
        resume.setUserId(userId);
        resume.setTemplateId(templateId);
        resume.setName("导入的简历");
        resume.setIsTemplate(0);
        resume.setStatus("draft");
        // Inherit template style config
        if (templateId != null) {
            ResumeTemplate template = resumeTemplateMapper.selectById(templateId);
            if (template != null) {
                resume.setStyleConfig(template.getStyleConfig());
            }
        }
        resumeMapper.insert(resume);

        // Parse resultJson and create module data
        try {
            Map<String, Object> data = objectMapper.readValue(task.getResultJson(), Map.class);
            int order = 0;

            // BASIC
            Object basicInfo = data.get("basicInfo");
            if (basicInfo != null) {
                ResumeModuleData mod = new ResumeModuleData();
                mod.setResumeId(resume.getId());
                mod.setModuleType("BASIC");
                mod.setModuleName("基本信息");
                mod.setOrderIndex(order++);
                mod.setDataJson(objectMapper.writeValueAsString(basicInfo));
                resumeModuleDataMapper.insert(mod);
            }

            // EDUCATION
            Object education = data.get("education");
            if (education instanceof List && !((List<?>) education).isEmpty()) {
                ResumeModuleData mod = new ResumeModuleData();
                mod.setResumeId(resume.getId());
                mod.setModuleType("EDUCATION");
                mod.setModuleName("教育经历");
                mod.setOrderIndex(order++);
                mod.setDataJson(objectMapper.writeValueAsString(education));
                resumeModuleDataMapper.insert(mod);
            }

            // WORK
            Object work = data.get("workExperience");
            if (work instanceof List && !((List<?>) work).isEmpty()) {
                ResumeModuleData mod = new ResumeModuleData();
                mod.setResumeId(resume.getId());
                mod.setModuleType("WORK");
                mod.setModuleName("工作经历");
                mod.setOrderIndex(order++);
                mod.setDataJson(objectMapper.writeValueAsString(work));
                resumeModuleDataMapper.insert(mod);
            }

            // PROJECT
            Object project = data.get("projectExperience");
            if (project instanceof List && !((List<?>) project).isEmpty()) {
                ResumeModuleData mod = new ResumeModuleData();
                mod.setResumeId(resume.getId());
                mod.setModuleType("PROJECT");
                mod.setModuleName("项目经历");
                mod.setOrderIndex(order++);
                mod.setDataJson(objectMapper.writeValueAsString(project));
                resumeModuleDataMapper.insert(mod);
            }

            // SKILL
            Object skills = data.get("skills");
            if (skills instanceof List && !((List<?>) skills).isEmpty()) {
                List<Object> skillList = (List<Object>) skills;
                List<Map<String, String>> skillMaps = skillList.stream()
                        .map(s -> s instanceof String ? Map.of("name", (String) s) : (Map<String, String>) s)
                        .collect(java.util.stream.Collectors.toList());
                ResumeModuleData mod = new ResumeModuleData();
                mod.setResumeId(resume.getId());
                mod.setModuleType("SKILL");
                mod.setModuleName("专业技能");
                mod.setOrderIndex(order++);
                mod.setDataJson(objectMapper.writeValueAsString(skillMaps));
                resumeModuleDataMapper.insert(mod);
            }
        } catch (Exception e) {
            log.error("导入解析结果失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "导入失败: " + e.getMessage());
        }

        return resume.getId();
    }
}

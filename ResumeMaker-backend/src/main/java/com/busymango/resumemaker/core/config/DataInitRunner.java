package com.busymango.resumemaker.core.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.entity.TemplateModule;
import com.busymango.resumemaker.resume.mapper.ResumeTemplateMapper;
import com.busymango.resumemaker.resume.mapper.TemplateModuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitRunner implements CommandLineRunner {

    private final ResumeTemplateMapper resumeTemplateMapper;
    private final TemplateModuleMapper templateModuleMapper;

    @Override
    public void run(String... args) {
        LambdaQueryWrapper<ResumeTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResumeTemplate::getIsSystem, 1);
        Long count = resumeTemplateMapper.selectCount(wrapper);
        if (count > 0) {
            log.info("系统模板已存在，跳过初始化");
            return;
        }

        log.info("初始化预设简历模板...");

        ResumeTemplate tpl = new ResumeTemplate();
        tpl.setName("标准简历模板");
        tpl.setDescription("适用于大多数求职场景的标准简历格式");
        tpl.setIsSystem(1);
        tpl.setLayoutConfig("{\"columns\":1,\"pageMargin\":40}");
        tpl.setStyleConfig("{\"fontFamily\":\"Microsoft YaHei\",\"fontSize\":14}");
        resumeTemplateMapper.insert(tpl);

        insertModule(tpl.getId(), "BASIC", "基本信息", 0,
                "{\"name\":\"\",\"phone\":\"\",\"email\":\"\",\"location\":\"\",\"summary\":\"\"}");
        insertModule(tpl.getId(), "EDUCATION", "教育经历", 1,
                "[{\"school\":\"\",\"degree\":\"\",\"major\":\"\",\"startTime\":\"\",\"endTime\":\"\"}]");
        insertModule(tpl.getId(), "WORK", "工作经历", 2,
                "[{\"company\":\"\",\"position\":\"\",\"startTime\":\"\",\"endTime\":\"\",\"content\":\"\"}]");
        insertModule(tpl.getId(), "PROJECT", "项目经历", 3,
                "[{\"projectName\":\"\",\"role\":\"\",\"startTime\":\"\",\"endTime\":\"\",\"description\":\"\"}]");
        insertModule(tpl.getId(), "SKILL", "专业技能", 4,
                "[{\"name\":\"\"}]");

        log.info("预设简历模板初始化完成，ID: {}", tpl.getId());
    }

    private void insertModule(Long templateId, String type, String name, int order, String configJson) {
        TemplateModule m = new TemplateModule();
        m.setTemplateId(templateId);
        m.setModuleType(type);
        m.setModuleName(name);
        m.setOrderIndex(order);
        m.setConfigJson(configJson);
        templateModuleMapper.insert(m);
    }
}

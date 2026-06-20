package com.busymango.resumemaker.resume.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busymango.resumemaker.resume.common.dto.ResumeCreateDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeModuleDataVO;
import com.busymango.resumemaker.resume.common.dto.ResumeUpdateDTO;
import com.busymango.resumemaker.resume.common.dto.ResumeVO;
import com.busymango.resumemaker.resume.entity.Resume;
import com.busymango.resumemaker.resume.entity.ResumeModuleData;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.entity.TemplateModule;
import com.busymango.resumemaker.resume.mapper.ResumeMapper;
import com.busymango.resumemaker.resume.mapper.ResumeModuleDataMapper;
import com.busymango.resumemaker.resume.mapper.ResumeTemplateMapper;
import com.busymango.resumemaker.resume.mapper.TemplateModuleMapper;
import com.busymango.resumemaker.resume.service.ResumeService;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeServiceImpl implements ResumeService {

    private final ResumeMapper resumeMapper;
    private final ResumeModuleDataMapper resumeModuleDataMapper;
    private final ResumeTemplateMapper resumeTemplateMapper;
    private final TemplateModuleMapper templateModuleMapper;

    @Override
    @Transactional
    public Long createResume(Long userId, ResumeCreateDTO dto) {
        ResumeTemplate template = resumeTemplateMapper.selectById(dto.getTemplateId());
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模板不存在");
        }

        Resume resume = new Resume();
        resume.setUserId(userId);
        resume.setTemplateId(dto.getTemplateId());
        resume.setName(dto.getName());
        resume.setIsTemplate(0);
        resume.setStatus("draft");
        resume.setStyleConfig(template.getStyleConfig());
        resumeMapper.insert(resume);

        // Copy template modules as initial resume module data
        LambdaQueryWrapper<TemplateModule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TemplateModule::getTemplateId, dto.getTemplateId());
        wrapper.orderByAsc(TemplateModule::getOrderIndex);
        List<TemplateModule> templateModules = templateModuleMapper.selectList(wrapper);

        for (TemplateModule tm : templateModules) {
            ResumeModuleData moduleData = new ResumeModuleData();
            moduleData.setResumeId(resume.getId());
            moduleData.setModuleType(tm.getModuleType());
            moduleData.setModuleName(tm.getModuleName());
            moduleData.setOrderIndex(tm.getOrderIndex());
            moduleData.setDataJson(tm.getConfigJson());
            resumeModuleDataMapper.insert(moduleData);
        }

        return resume.getId();
    }

    @Override
    public IPage<ResumeVO> getResumeList(Long userId, Integer page, Integer size) {
        Page<Resume> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Resume> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Resume::getUserId, userId);
        wrapper.orderByDesc(Resume::getUpdatedAt);
        IPage<Resume> resumePage = resumeMapper.selectPage(pageParam, wrapper);

        return resumePage.convert(resume -> {
            ResumeVO vo = toResumeVO(resume);
            // Include template name
            if (resume.getTemplateId() != null) {
                ResumeTemplate template = resumeTemplateMapper.selectById(resume.getTemplateId());
                if (template != null) {
                    vo.setTemplateName(template.getName());
                }
            }
            return vo;
        });
    }

    @Override
    public ResumeVO getResumeDetail(Long id, Long userId) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权查看此简历");
        }

        ResumeVO vo = toResumeVO(resume);
        if (resume.getTemplateId() != null) {
            ResumeTemplate template = resumeTemplateMapper.selectById(resume.getTemplateId());
            if (template != null) {
                vo.setTemplateName(template.getName());
            }
        }

        LambdaQueryWrapper<ResumeModuleData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResumeModuleData::getResumeId, id);
        wrapper.orderByAsc(ResumeModuleData::getOrderIndex);
        List<ResumeModuleData> modules = resumeModuleDataMapper.selectList(wrapper);

        vo.setModules(modules.stream().map(m -> {
            ResumeModuleDataVO mvo = new ResumeModuleDataVO();
            mvo.setId(m.getId());
            mvo.setModuleType(m.getModuleType());
            mvo.setModuleName(m.getModuleName());
            mvo.setOrderIndex(m.getOrderIndex());
            mvo.setDataJson(m.getDataJson());
            return mvo;
        }).collect(Collectors.toList()));

        return vo;
    }

    @Override
    @Transactional
    public void updateResume(Long id, Long userId, ResumeUpdateDTO dto) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权修改此简历");
        }

        if (dto.getName() != null) {
            resume.setName(dto.getName());
        }
        if (dto.getStatus() != null) {
            resume.setStatus(dto.getStatus());
        }
        if (dto.getStyleConfig() != null) {
            resume.setStyleConfig(dto.getStyleConfig());
        }
        resumeMapper.updateById(resume);
    }

    @Override
    @Transactional
    public void deleteResume(Long id, Long userId) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权删除此简历");
        }

        LambdaQueryWrapper<ResumeModuleData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResumeModuleData::getResumeId, id);
        resumeModuleDataMapper.delete(wrapper);

        resumeMapper.deleteById(id);
    }

    @Override
    @Transactional
    public Long copyResume(Long id, Long userId) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权复制此简历");
        }

        Resume copy = new Resume();
        copy.setUserId(userId);
        copy.setTemplateId(resume.getTemplateId());
        copy.setName(resume.getName() + "(副本)");
        copy.setIsTemplate(resume.getIsTemplate());
        copy.setStatus("draft");
        copy.setStyleConfig(resume.getStyleConfig());
        resumeMapper.insert(copy);

        LambdaQueryWrapper<ResumeModuleData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResumeModuleData::getResumeId, id);
        wrapper.orderByAsc(ResumeModuleData::getOrderIndex);
        List<ResumeModuleData> modules = resumeModuleDataMapper.selectList(wrapper);

        for (ResumeModuleData m : modules) {
            ResumeModuleData newModule = new ResumeModuleData();
            newModule.setResumeId(copy.getId());
            newModule.setModuleType(m.getModuleType());
            newModule.setModuleName(m.getModuleName());
            newModule.setOrderIndex(m.getOrderIndex());
            newModule.setDataJson(m.getDataJson());
            resumeModuleDataMapper.insert(newModule);
        }

        return copy.getId();
    }

    @Override
    @Transactional
    public Long toTemplate(Long id, Long userId) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "简历不存在");
        }
        if (!resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权操作此简历");
        }

        ResumeTemplate template = new ResumeTemplate();
        template.setName(resume.getName());
        template.setDescription("从简历转换的模板");
        template.setIsSystem(0);
        template.setCreatedBy(userId);
        resumeTemplateMapper.insert(template);

        LambdaQueryWrapper<ResumeModuleData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResumeModuleData::getResumeId, id);
        wrapper.orderByAsc(ResumeModuleData::getOrderIndex);
        List<ResumeModuleData> modules = resumeModuleDataMapper.selectList(wrapper);

        for (ResumeModuleData m : modules) {
            TemplateModule tm = new TemplateModule();
            tm.setTemplateId(template.getId());
            tm.setModuleType(m.getModuleType());
            tm.setModuleName(m.getModuleName());
            tm.setOrderIndex(m.getOrderIndex());
            tm.setConfigJson(m.getDataJson());
            templateModuleMapper.insert(tm);
        }

        return template.getId();
    }

    private ResumeVO toResumeVO(Resume resume) {
        ResumeVO vo = new ResumeVO();
        vo.setId(resume.getId());
        vo.setUserId(resume.getUserId());
        vo.setTemplateId(resume.getTemplateId());
        vo.setName(resume.getName());
        vo.setIsTemplate(resume.getIsTemplate());
        vo.setStatus(resume.getStatus());
        vo.setStyleConfig(resume.getStyleConfig());
        vo.setCreatedAt(resume.getCreatedAt());
        vo.setUpdatedAt(resume.getUpdatedAt());
        return vo;
    }
}

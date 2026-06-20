package com.busymango.resumemaker.resume.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.resume.common.dto.TemplateDTO;
import com.busymango.resumemaker.resume.common.dto.TemplateModuleDTO;
import com.busymango.resumemaker.resume.common.dto.TemplateModuleVO;
import com.busymango.resumemaker.resume.common.dto.TemplateVO;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.entity.TemplateModule;
import com.busymango.resumemaker.resume.mapper.ResumeTemplateMapper;
import com.busymango.resumemaker.resume.mapper.TemplateModuleMapper;
import com.busymango.resumemaker.resume.service.TemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateServiceImpl implements TemplateService {

    private final ResumeTemplateMapper resumeTemplateMapper;
    private final TemplateModuleMapper templateModuleMapper;

    @Override
    @Transactional
    public Long createTemplate(Long userId, TemplateDTO dto) {
        ResumeTemplate template = new ResumeTemplate();
        template.setName(dto.getName());
        template.setDescription(dto.getDescription());
        template.setCoverImage(dto.getCoverImage());
        template.setLayoutConfig(dto.getLayoutConfig());
        template.setStyleConfig(dto.getStyleConfig());
        template.setIsSystem(dto.getIsSystem() != null ? dto.getIsSystem() : 0);
        template.setCreatedBy(userId);
        resumeTemplateMapper.insert(template);

        if (dto.getModules() != null && !dto.getModules().isEmpty()) {
            for (int i = 0; i < dto.getModules().size(); i++) {
                TemplateModuleDTO moduleDTO = dto.getModules().get(i);
                TemplateModule module = new TemplateModule();
                module.setTemplateId(template.getId());
                module.setModuleType(moduleDTO.getModuleType());
                module.setModuleName(moduleDTO.getModuleName());
                module.setOrderIndex(moduleDTO.getOrderIndex() != null ? moduleDTO.getOrderIndex() : i);
                module.setConfigJson(moduleDTO.getConfigJson());
                templateModuleMapper.insert(module);
            }
        }

        return template.getId();
    }

    @Override
    public IPage<ResumeTemplate> getTemplateList(Integer page, Integer size, String keyword, Integer isSystem) {
        Page<ResumeTemplate> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<ResumeTemplate> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(ResumeTemplate::getName, keyword);
        }
        if (isSystem != null) {
            wrapper.eq(ResumeTemplate::getIsSystem, isSystem);
        }
        wrapper.orderByDesc(ResumeTemplate::getCreatedAt);
        return resumeTemplateMapper.selectPage(pageParam, wrapper);
    }

    @Override
    public TemplateVO getTemplateDetail(Long id) {
        ResumeTemplate template = resumeTemplateMapper.selectById(id);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模板不存在");
        }

        TemplateVO vo = new TemplateVO();
        vo.setId(template.getId());
        vo.setName(template.getName());
        vo.setDescription(template.getDescription());
        vo.setCoverImage(template.getCoverImage());
        vo.setLayoutConfig(template.getLayoutConfig());
        vo.setStyleConfig(template.getStyleConfig());
        vo.setIsSystem(template.getIsSystem());
        vo.setCreatedBy(template.getCreatedBy());
        vo.setCreatedAt(template.getCreatedAt());

        LambdaQueryWrapper<TemplateModule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TemplateModule::getTemplateId, id);
        wrapper.orderByAsc(TemplateModule::getOrderIndex);
        List<TemplateModule> modules = templateModuleMapper.selectList(wrapper);

        vo.setModules(modules.stream().map(m -> {
            TemplateModuleVO mvo = new TemplateModuleVO();
            mvo.setId(m.getId());
            mvo.setModuleType(m.getModuleType());
            mvo.setModuleName(m.getModuleName());
            mvo.setOrderIndex(m.getOrderIndex());
            mvo.setConfigJson(m.getConfigJson());
            return mvo;
        }).collect(Collectors.toList()));

        return vo;
    }

    @Override
    @Transactional
    public void updateTemplate(Long id, Long userId, TemplateDTO dto) {
        ResumeTemplate template = resumeTemplateMapper.selectById(id);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模板不存在");
        }
        if (!template.getCreatedBy().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权修改此模板");
        }

        template.setName(dto.getName());
        template.setDescription(dto.getDescription());
        template.setCoverImage(dto.getCoverImage());
        template.setLayoutConfig(dto.getLayoutConfig());
        template.setStyleConfig(dto.getStyleConfig());
        if (dto.getIsSystem() != null) {
            template.setIsSystem(dto.getIsSystem());
        }
        resumeTemplateMapper.updateById(template);

        if (dto.getModules() != null) {
            LambdaQueryWrapper<TemplateModule> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TemplateModule::getTemplateId, id);
            templateModuleMapper.delete(wrapper);

            for (int i = 0; i < dto.getModules().size(); i++) {
                TemplateModuleDTO moduleDTO = dto.getModules().get(i);
                TemplateModule module = new TemplateModule();
                module.setTemplateId(id);
                module.setModuleType(moduleDTO.getModuleType());
                module.setModuleName(moduleDTO.getModuleName());
                module.setOrderIndex(moduleDTO.getOrderIndex() != null ? moduleDTO.getOrderIndex() : i);
                module.setConfigJson(moduleDTO.getConfigJson());
                templateModuleMapper.insert(module);
            }
        }
    }

    @Override
    @Transactional
    public void deleteTemplate(Long id, Long userId) {
        ResumeTemplate template = resumeTemplateMapper.selectById(id);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模板不存在");
        }
        if (!template.getCreatedBy().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "无权删除此模板");
        }

        LambdaQueryWrapper<TemplateModule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TemplateModule::getTemplateId, id);
        templateModuleMapper.delete(wrapper);

        resumeTemplateMapper.deleteById(id);
    }
}

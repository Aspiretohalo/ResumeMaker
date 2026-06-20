package com.busymango.resumemaker.resume.service.impl;

import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.resume.entity.TemplateModule;
import com.busymango.resumemaker.resume.mapper.TemplateModuleMapper;
import com.busymango.resumemaker.resume.service.TemplateModuleService;
import com.busymango.resumemaker.resume.common.dto.TemplateModuleDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateModuleServiceImpl implements TemplateModuleService {

    private final TemplateModuleMapper templateModuleMapper;

    @Override
    public Long addModule(Long templateId, TemplateModuleDTO dto) {
        TemplateModule module = new TemplateModule();
        module.setTemplateId(templateId);
        module.setModuleType(dto.getModuleType());
        module.setModuleName(dto.getModuleName());
        module.setOrderIndex(dto.getOrderIndex() != null ? dto.getOrderIndex() : 0);
        module.setConfigJson(dto.getConfigJson());
        templateModuleMapper.insert(module);
        return module.getId();
    }

    @Override
    public void updateModule(Long id, TemplateModuleDTO dto) {
        TemplateModule module = templateModuleMapper.selectById(id);
        if (module == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模块不存在");
        }
        module.setModuleType(dto.getModuleType());
        module.setModuleName(dto.getModuleName());
        module.setOrderIndex(dto.getOrderIndex());
        module.setConfigJson(dto.getConfigJson());
        templateModuleMapper.updateById(module);
    }

    @Override
    public void deleteModule(Long id) {
        if (templateModuleMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模块不存在");
        }
        templateModuleMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void sortModules(Long templateId, List<Long> moduleIds) {
        for (int i = 0; i < moduleIds.size(); i++) {
            TemplateModule module = templateModuleMapper.selectById(moduleIds.get(i));
            if (module != null && module.getTemplateId().equals(templateId)) {
                module.setOrderIndex(i);
                templateModuleMapper.updateById(module);
            }
        }
    }
}

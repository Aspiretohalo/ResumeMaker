package com.busymango.resumemaker.resume.service;

import com.busymango.resumemaker.resume.common.dto.TemplateModuleDTO;

import java.util.List;

public interface TemplateModuleService {

    Long addModule(Long templateId, TemplateModuleDTO dto);

    void updateModule(Long id, TemplateModuleDTO dto);

    void deleteModule(Long id);

    void sortModules(Long templateId, List<Long> moduleIds);
}

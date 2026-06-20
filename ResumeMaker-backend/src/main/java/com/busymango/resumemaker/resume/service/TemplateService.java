package com.busymango.resumemaker.resume.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.busymango.resumemaker.resume.common.dto.TemplateDTO;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.common.dto.TemplateVO;

public interface TemplateService {

    Long createTemplate(Long userId, TemplateDTO dto);

    IPage<ResumeTemplate> getTemplateList(Integer page, Integer size, String keyword, Integer isSystem);

    TemplateVO getTemplateDetail(Long id);

    void updateTemplate(Long id, Long userId, TemplateDTO dto);

    void deleteTemplate(Long id, Long userId);
}

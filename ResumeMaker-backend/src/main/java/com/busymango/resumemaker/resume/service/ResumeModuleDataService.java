package com.busymango.resumemaker.resume.service;

import com.busymango.resumemaker.resume.common.dto.ResumeModuleDataDTO;
import com.busymango.resumemaker.resume.entity.ResumeModuleData;

import java.util.List;

public interface ResumeModuleDataService {

    void saveModuleData(Long resumeId, Long userId, List<ResumeModuleDataDTO> modules);

    ResumeModuleData addModuleData(Long resumeId, Long userId, ResumeModuleDataDTO dto);

    void deleteModuleData(Long id, Long userId);
}

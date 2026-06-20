package com.busymango.resumemaker.resume.service;

import com.busymango.resumemaker.resume.entity.ResumeParseTask;
import org.springframework.web.multipart.MultipartFile;

public interface ResumeParseService {

    ResumeParseTask uploadAndParse(Long userId, MultipartFile file);

    ResumeParseTask getParseResult(Long id, Long userId);

    Long importParseResult(Long taskId, Long templateId, Long userId);
}

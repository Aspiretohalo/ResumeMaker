package com.busymango.resumemaker.resume.common.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResumeVO {
    private Long id;
    private Long userId;
    private Long templateId;
    private String templateName;
    private String name;
    private Integer isTemplate;
    private String status;
    private String styleConfig;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ResumeModuleDataVO> modules;
}

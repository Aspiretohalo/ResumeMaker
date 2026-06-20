package com.busymango.resumemaker.resume.common.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TemplateVO {
    private Long id;
    private String name;
    private String description;
    private String coverImage;
    private String layoutConfig;
    private String styleConfig;
    private Integer isSystem;
    private Long createdBy;
    private LocalDateTime createdAt;
    private List<TemplateModuleVO> modules;
}

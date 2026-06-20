package com.busymango.resumemaker.resume.common.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TemplateModuleDTO {
    private Long id;
    @NotBlank
    private String moduleType;
    @NotBlank
    private String moduleName;
    private Integer orderIndex;
    private String configJson;
}

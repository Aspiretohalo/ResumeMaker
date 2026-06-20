package com.busymango.resumemaker.resume.common.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class TemplateDTO {
    @NotBlank(message = "模板名称不能为空")
    private String name;
    private String description;
    private String coverImage;
    private String layoutConfig;
    private String styleConfig;
    private Integer isSystem;
    private List<TemplateModuleDTO> modules;
}

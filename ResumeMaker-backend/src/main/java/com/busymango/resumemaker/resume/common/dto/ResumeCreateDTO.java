package com.busymango.resumemaker.resume.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ResumeCreateDTO {
    @NotNull
    private Long templateId;
    @NotBlank
    private String name;
}

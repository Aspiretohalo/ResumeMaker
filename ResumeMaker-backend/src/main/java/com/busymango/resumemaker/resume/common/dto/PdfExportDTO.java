package com.busymango.resumemaker.resume.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PdfExportDTO {

    @NotBlank
    @Size(max = 15_000_000)
    private String html;

    @Size(max = 120)
    private String fileName;
}

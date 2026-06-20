package com.busymango.resumemaker.resume.common.dto;

import lombok.Data;

@Data
public class ResumeModuleDataVO {
    private Long id;
    private String moduleType;
    private String moduleName;
    private Integer orderIndex;
    private String dataJson;
}

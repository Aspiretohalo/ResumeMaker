package com.busymango.resumemaker.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("template_module")
public class TemplateModule {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long templateId;
    private String moduleType;
    private String moduleName;
    private Integer orderIndex;
    private String configJson;
}

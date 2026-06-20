package com.busymango.resumemaker.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("resume_module_data")
public class ResumeModuleData {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long resumeId;
    private String moduleType;
    private String moduleName;
    private Integer orderIndex;
    private String dataJson;
}

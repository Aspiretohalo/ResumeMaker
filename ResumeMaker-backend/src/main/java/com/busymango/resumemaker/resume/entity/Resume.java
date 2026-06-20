package com.busymango.resumemaker.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("resume")
public class Resume {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long templateId;
    private String name;
    private Integer isTemplate;
    private String status;
    private String styleConfig;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

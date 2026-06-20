package com.busymango.resumemaker.resume.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("resume_parse_task")
public class ResumeParseTask {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String fileUrl;
    private String status;
    private String resultJson;
    private LocalDateTime createdAt;
}

package com.busymango.resumemaker.resume.common.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String role;
    private LocalDateTime createdAt;
}

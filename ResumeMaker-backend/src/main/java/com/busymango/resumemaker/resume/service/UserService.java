package com.busymango.resumemaker.resume.service;

import com.busymango.resumemaker.resume.common.dto.UserInfoVO;

public interface UserService {

    void register(String username, String password, String nickname);

    String login(String username, String password);

    UserInfoVO getUserInfo(Long userId);
}

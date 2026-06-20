package com.busymango.resumemaker.resume.controller;

import com.busymango.resumemaker.core.annotation.PublicApi;
import com.busymango.resumemaker.core.common.BaseResponse;
import com.busymango.resumemaker.core.common.ResultUtils;
import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.resume.common.dto.LoginDTO;
import com.busymango.resumemaker.resume.common.dto.RegisterDTO;
import com.busymango.resumemaker.resume.common.dto.UserInfoVO;
import com.busymango.resumemaker.resume.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PublicApi
    @PostMapping("/register")
    public BaseResponse<Void> register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto.getUsername(), dto.getPassword(), dto.getNickname());
        return ResultUtils.success(null);
    }

    @PublicApi
    @PostMapping("/login")
    public BaseResponse<Map<String, String>> login(@Valid @RequestBody LoginDTO dto) {
        String token = userService.login(dto.getUsername(), dto.getPassword());
        return ResultUtils.success(Map.of("token", token));
    }

    @GetMapping("/userinfo")
    public BaseResponse<UserInfoVO> getUserInfo() {
        Long userId = UserContext.getUserId();
        return ResultUtils.success(userService.getUserInfo(userId));
    }
}

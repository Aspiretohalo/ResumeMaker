package com.busymango.resumemaker.resume.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.busymango.resumemaker.core.annotation.AuthCheck;
import com.busymango.resumemaker.core.common.BaseResponse;
import com.busymango.resumemaker.core.common.ResultUtils;
import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.resume.common.dto.UserInfoVO;
import com.busymango.resumemaker.resume.entity.ResumeParseTask;
import com.busymango.resumemaker.resume.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @AuthCheck(mustRole = "ADMIN")
    @PutMapping("/template/{id}/publish")
    public BaseResponse<Void> publishTemplate(@PathVariable Long id) {
        adminService.publishTemplate(id, UserContext.getUserId());
        return ResultUtils.success(null);
    }

    @AuthCheck(mustRole = "ADMIN")
    @PutMapping("/template/{id}/unpublish")
    public BaseResponse<Void> unpublishTemplate(@PathVariable Long id) {
        adminService.unpublishTemplate(id, UserContext.getUserId());
        return ResultUtils.success(null);
    }

    @AuthCheck(mustRole = "ADMIN")
    @GetMapping("/user/list")
    public BaseResponse<IPage<UserInfoVO>> getUserList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return ResultUtils.success(adminService.getUserList(UserContext.getUserId(), page, size));
    }

    @AuthCheck(mustRole = "ADMIN")
    @PutMapping("/user/{id}/disable")
    public BaseResponse<Void> disableUser(@PathVariable Long id) {
        adminService.disableUser(id, UserContext.getUserId());
        return ResultUtils.success(null);
    }

    @AuthCheck(mustRole = "ADMIN")
    @GetMapping("/parse-task/list")
    public BaseResponse<IPage<ResumeParseTask>> getParseTaskList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return ResultUtils.success(adminService.getParseTaskList(UserContext.getUserId(), page, size));
    }
}

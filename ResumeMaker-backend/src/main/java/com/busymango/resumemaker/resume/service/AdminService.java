package com.busymango.resumemaker.resume.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.busymango.resumemaker.resume.common.dto.UserInfoVO;
import com.busymango.resumemaker.resume.entity.ResumeParseTask;

public interface AdminService {

    void publishTemplate(Long templateId, Long userId);

    void unpublishTemplate(Long templateId, Long userId);

    IPage<UserInfoVO> getUserList(Long userId, Integer page, Integer size);

    void disableUser(Long targetUserId, Long userId);

    IPage<ResumeParseTask> getParseTaskList(Long userId, Integer page, Integer size);
}

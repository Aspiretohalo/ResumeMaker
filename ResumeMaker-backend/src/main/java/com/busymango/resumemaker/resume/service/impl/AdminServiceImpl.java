package com.busymango.resumemaker.resume.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.resume.common.dto.UserInfoVO;
import com.busymango.resumemaker.resume.entity.ResumeParseTask;
import com.busymango.resumemaker.resume.entity.ResumeTemplate;
import com.busymango.resumemaker.resume.entity.User;
import com.busymango.resumemaker.resume.mapper.ResumeParseTaskMapper;
import com.busymango.resumemaker.resume.mapper.ResumeTemplateMapper;
import com.busymango.resumemaker.resume.mapper.UserMapper;
import com.busymango.resumemaker.resume.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserMapper userMapper;
    private final ResumeTemplateMapper resumeTemplateMapper;
    private final ResumeParseTaskMapper resumeParseTaskMapper;

    private void checkAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "需要管理员权限");
        }
    }

    @Override
    public void publishTemplate(Long templateId, Long userId) {
        checkAdmin(userId);
        ResumeTemplate template = resumeTemplateMapper.selectById(templateId);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模板不存在");
        }
        template.setIsSystem(1);
        resumeTemplateMapper.updateById(template);
    }

    @Override
    public void unpublishTemplate(Long templateId, Long userId) {
        checkAdmin(userId);
        ResumeTemplate template = resumeTemplateMapper.selectById(templateId);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "模板不存在");
        }
        template.setIsSystem(0);
        resumeTemplateMapper.updateById(template);
    }

    @Override
    public IPage<UserInfoVO> getUserList(Long userId, Integer page, Integer size) {
        checkAdmin(userId);
        Page<User> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(User::getCreatedAt);
        IPage<User> userPage = userMapper.selectPage(pageParam, wrapper);

        return userPage.convert(user -> {
            UserInfoVO vo = new UserInfoVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
            vo.setRole(user.getRole());
            vo.setCreatedAt(user.getCreatedAt());
            return vo;
        });
    }

    @Override
    public void disableUser(Long targetUserId, Long userId) {
        checkAdmin(userId);
        User target = userMapper.selectById(targetUserId);
        if (target == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        if ("ADMIN".equals(target.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "不能禁用管理员");
        }
        target.setRole("DISABLED");
        userMapper.updateById(target);
    }

    @Override
    public IPage<ResumeParseTask> getParseTaskList(Long userId, Integer page, Integer size) {
        checkAdmin(userId);
        Page<ResumeParseTask> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<ResumeParseTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ResumeParseTask::getCreatedAt);
        return resumeParseTaskMapper.selectPage(pageParam, wrapper);
    }
}

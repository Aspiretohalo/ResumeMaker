package com.busymango.resumemaker.core.aop;

import cn.hutool.jwt.JWT;
import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.core.common.UserContext;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.busymango.resumemaker.core.utils.JwtUtils;
import com.busymango.resumemaker.resume.entity.User;
import com.busymango.resumemaker.resume.mapper.UserMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Objects;

@Aspect
@Component
@Slf4j
@Order(1)
public class UserAspect {

    @Resource
    private UserMapper userMapper;

    @Resource
    private JwtUtils jwtUtils;

    @Pointcut("execution(* com.busymango.resumemaker..*.controller.*.*(..)) && !@annotation(com.busymango.resumemaker.core.annotation.PublicApi)")
    public void requireAuth() {
    }

    @Around("requireAuth()")
    public Object aroundAdvice(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) Objects.requireNonNull(RequestContextHolder.getRequestAttributes())).getRequest();
        String token = request.getHeader("Authorization");

        if (token == null || !token.startsWith("Bearer ")) {
            log.warn("Authorization token is missing or invalid");
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录或token缺失");
        }

        token = token.substring(7);
        JWT jwt;
        try {
            jwt = jwtUtils.parseToken(token);
        } catch (Exception e) {
            log.warn("Token验证失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "token已过期或无效，请重新登录");
        }

        String userIdStr = jwt.getPayload("userId").toString();
        Long userId = Long.valueOf(userIdStr);
        User user = userMapper.selectById(userId);

        if (user == null) {
            log.warn("User not found: {}", userId);
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "用户不存在");
        }

        UserContext.UserInfo userInfo = new UserContext.UserInfo(userId, user.getUsername(), user.getRole());
        log.info("User authenticated: userId={}, username={}", userId, user.getUsername());

        UserContext.set(userInfo);

        try {
            return joinPoint.proceed();
        } finally {
            UserContext.clear();
        }
    }
}

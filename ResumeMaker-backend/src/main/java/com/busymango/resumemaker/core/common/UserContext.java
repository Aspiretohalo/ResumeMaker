package com.busymango.resumemaker.core.common;

import com.busymango.resumemaker.core.exception.BusinessException;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

public class UserContext {
    private static final ThreadLocal<UserInfo> CURRENT_USER = new ThreadLocal<>();

    public static void set(UserInfo userInfo) { CURRENT_USER.set(userInfo); }
    public static UserInfo get() { return CURRENT_USER.get(); }

    public static Long getUserId() {
        UserInfo info = CURRENT_USER.get();
        if (info == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "用户未登录");
        }
        return info.getUserId();
    }

    public static String getUsername() {
        UserInfo info = CURRENT_USER.get();
        return info != null ? info.getUsername() : null;
    }

    public static String getRole() {
        UserInfo info = CURRENT_USER.get();
        return info != null ? info.getRole() : null;
    }

    public static void clear() { CURRENT_USER.remove(); }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UserInfo {
        private Long userId;
        private String username;
        private String role;
    }
}

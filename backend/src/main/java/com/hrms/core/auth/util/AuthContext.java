package com.hrms.core.auth.util;

import java.util.List;

/**
 * 认证上下文（ThreadLocal 存储）
 */
public class AuthContext {
    private static final ThreadLocal<Long> userIdHolder = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> rolesHolder = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        userIdHolder.set(userId);
    }

    public static Long getUserId() {
        return userIdHolder.get();
    }

    public static void setRoles(List<String> roles) {
        rolesHolder.set(roles);
    }

    public static List<String> getRoles() {
        return rolesHolder.get();
    }

    public static void clear() {
        userIdHolder.remove();
        rolesHolder.remove();
    }
}

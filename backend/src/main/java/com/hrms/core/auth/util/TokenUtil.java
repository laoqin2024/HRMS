package com.hrms.core.auth.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 工具类（内存存储，第一版）
 */
public class TokenUtil {
    // token -> userId 映射
    private static final Map<String, Long> tokenMap = new ConcurrentHashMap<>();

    /**
     * 生成 token
     */
    public static String generateToken(Long userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenMap.put(token, userId);
        return token;
    }

    /**
     * 根据 token 获取 userId
     */
    public static Long getUserId(String token) {
        return tokenMap.get(token);
    }

    /**
     * 删除 token
     */
    public static void removeToken(String token) {
        tokenMap.remove(token);
    }
}

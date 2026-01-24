package com.hrms.core.auth.service.impl;

import com.hrms.core.auth.service.RefreshTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Refresh Token 服务实现
 * 使用内存 Map 存储 Refresh Token（不引入 Redis）
 */
@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    @Value("${refresh.expireSeconds:604800}")
    private Long expireSeconds;

    // 内存存储：refreshToken -> RefreshTokenRecord
    private final Map<String, RefreshTokenService.RefreshTokenRecord> tokenStore = new ConcurrentHashMap<>();

    /**
     * 生成 Refresh Token
     * 使用 UUID + SecureRandom 增强随机性
     */
    @Override
    public String generateRefreshToken(Long userId, String roleCode) {
        // 生成随机字符串：UUID + 随机数增强
        String baseToken = UUID.randomUUID().toString().replace("-", "");
        SecureRandom random = new SecureRandom();
        byte[] randomBytes = new byte[16];
        random.nextBytes(randomBytes);
        StringBuilder sb = new StringBuilder(baseToken);
        for (byte b : randomBytes) {
            sb.append(String.format("%02x", b));
        }
        String refreshToken = sb.toString();

        // 计算过期时间
        Date expireAt = new Date(System.currentTimeMillis() + expireSeconds * 1000);

        // 存储到内存 Map
        RefreshTokenService.RefreshTokenRecord record = new RefreshTokenService.RefreshTokenRecord(userId, roleCode, expireAt);
        tokenStore.put(refreshToken, record);

        return refreshToken;
    }

    /**
     * 校验 Refresh Token 是否有效
     */
    @Override
    public boolean validateRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            return false;
        }

        RefreshTokenService.RefreshTokenRecord record = tokenStore.get(refreshToken);
        if (record == null) {
            return false;
        }

        // 检查是否过期
        if (record.getExpireAt().before(new Date())) {
            // 过期后自动清理
            tokenStore.remove(refreshToken);
            return false;
        }

        return true;
    }

    /**
     * 获取 Refresh Token 记录
     */
    @Override
    public RefreshTokenRecord getRecord(String refreshToken) {
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            return null;
        }

        RefreshTokenService.RefreshTokenRecord record = tokenStore.get(refreshToken);
        if (record == null) {
            return null;
        }

        // 检查是否过期
        if (record.getExpireAt().before(new Date())) {
            // 过期后自动清理
            tokenStore.remove(refreshToken);
            return null;
        }

        return record;
    }

    /**
     * 撤销 Refresh Token
     */
    @Override
    public void revoke(String refreshToken) {
        if (refreshToken != null) {
            tokenStore.remove(refreshToken);
        }
    }
}

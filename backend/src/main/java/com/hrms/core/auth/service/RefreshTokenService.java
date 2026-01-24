package com.hrms.core.auth.service;

import java.util.Date;

/**
 * Refresh Token 服务接口
 */
public interface RefreshTokenService {
    /**
     * 生成 Refresh Token
     *
     * @param userId 用户ID
     * @param roleCode 角色代码
     * @return Refresh Token 字符串
     */
    String generateRefreshToken(Long userId, String roleCode);

    /**
     * 校验 Refresh Token 是否有效
     *
     * @param refreshToken Refresh Token 字符串
     * @return true 如果有效且未过期，否则返回 false
     */
    boolean validateRefreshToken(String refreshToken);

    /**
     * 获取 Refresh Token 记录
     *
     * @param refreshToken Refresh Token 字符串
     * @return RefreshTokenRecord，如果不存在或已过期返回 null
     */
    RefreshTokenRecord getRecord(String refreshToken);

    /**
     * 撤销 Refresh Token
     *
     * @param refreshToken Refresh Token 字符串
     */
    void revoke(String refreshToken);

    /**
     * Refresh Token 记录
     */
    class RefreshTokenRecord {
        private Long userId;
        private String roleCode;
        private Date expireAt;

        public RefreshTokenRecord(Long userId, String roleCode, Date expireAt) {
            this.userId = userId;
            this.roleCode = roleCode;
            this.expireAt = expireAt;
        }

        public Long getUserId() {
            return userId;
        }

        public String getRoleCode() {
            return roleCode;
        }

        public Date getExpireAt() {
            return expireAt;
        }
    }
}

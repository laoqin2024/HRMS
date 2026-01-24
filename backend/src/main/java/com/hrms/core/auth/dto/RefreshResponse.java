package com.hrms.core.auth.dto;

import lombok.Data;

/**
 * Refresh Token 响应 DTO
 */
@Data
public class RefreshResponse {
    private String token;          // 兼容字段，值等于 accessToken
    private String accessToken;    // 新的 JWT Access Token
    private String refreshToken;   // 新的 Refresh Token（轮换后）
}

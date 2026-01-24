package com.hrms.core.auth.dto;

import lombok.Data;

/**
 * Refresh Token 请求 DTO
 */
@Data
public class RefreshRequest {
    private String refreshToken;
}

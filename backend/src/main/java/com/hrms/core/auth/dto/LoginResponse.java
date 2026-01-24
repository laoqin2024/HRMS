package com.hrms.core.auth.dto;

import lombok.Data;
import java.util.List;

@Data
public class LoginResponse {
    private String token;          // 兼容字段，值等于 accessToken
    private String accessToken;     // JWT Access Token
    private String refreshToken;    // Refresh Token（随机字符串）
    private UserInfo user;

    @Data
    public static class UserInfo {
        private Long id;
        private String username;
        private List<RoleInfo> roles;
    }

    @Data
    public static class RoleInfo {
        private Long id;
        private String code;
        private String name;
    }
}

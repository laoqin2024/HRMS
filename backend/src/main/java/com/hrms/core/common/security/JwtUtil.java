package com.hrms.core.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 * 提供 JWT 生成、解析、校验能力
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expireSeconds}")
    private Long expireSeconds;

    /**
     * 获取签名密钥
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 移除 Bearer 前缀（如果存在）
     */
    private String removeBearerPrefix(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            return token.substring(7);
        }
        return token;
    }

    /**
     * 生成 JWT Token
     * 
     * @param userId 用户ID
     * @param username 用户名
     * @param roleCode 角色代码（例如 ADMIN/USER）
     * @return JWT Token 字符串
     */
    public String generateToken(Long userId, String username, String roleCode) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username != null ? username : "");
        claims.put("roleCode", roleCode != null ? roleCode : "");

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expireSeconds * 1000);

        return Jwts.builder()
                .claims(claims)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 解析 JWT Token，获取 Claims
     * 
     * @param token JWT Token 字符串（支持 Bearer 前缀）
     * @return Claims 对象
     * @throws RuntimeException 如果 token 格式错误、签名不合法或已过期
     */
    public Claims parseToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new RuntimeException("Token 不能为空");
        }

        String cleanToken = removeBearerPrefix(token);

        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(cleanToken)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new RuntimeException("Token 已过期", e);
        } catch (JwtException e) {
            throw new RuntimeException("Token 解析失败: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("Token 格式错误", e);
        }
    }

    /**
     * 校验 JWT Token 是否有效
     * 
     * @param token JWT Token 字符串（支持 Bearer 前缀）
     * @return true 如果 token 有效且未过期，否则返回 false
     */
    public boolean validateToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }

        try {
            Claims claims = parseToken(token);
            if (claims == null) {
                return false;
            }
            // 检查是否过期
            Date expiration = claims.getExpiration();
            return expiration != null && expiration.after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从 Token 中获取 userId
     * 
     * @param token JWT Token 字符串（支持 Bearer 前缀）
     * @return userId，如果解析失败返回 null
     */
    public Long getUserId(String token) {
        try {
            Claims claims = parseToken(token);
            if (claims == null) {
                return null;
            }
            Object userIdObj = claims.get("userId");
            if (userIdObj instanceof Number) {
                return ((Number) userIdObj).longValue();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从 Token 中获取 username
     * 
     * @param token JWT Token 字符串（支持 Bearer 前缀）
     * @return username，如果解析失败返回 null
     */
    public String getUsername(String token) {
        try {
            Claims claims = parseToken(token);
            if (claims == null) {
                return null;
            }
            return claims.get("username", String.class);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从 Token 中获取 roleCode
     * 
     * @param token JWT Token 字符串（支持 Bearer 前缀）
     * @return roleCode，如果解析失败返回 null
     */
    public String getRoleCode(String token) {
        try {
            Claims claims = parseToken(token);
            if (claims == null) {
                return null;
            }
            return claims.get("roleCode", String.class);
        } catch (Exception e) {
            return null;
        }
    }
}

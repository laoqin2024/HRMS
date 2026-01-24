package com.hrms.core.auth.interceptor;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrms.core.auth.entity.Role;
import com.hrms.core.auth.entity.UserRole;
import com.hrms.core.auth.mapper.RoleMapper;
import com.hrms.core.auth.mapper.UserRoleMapper;
import com.hrms.core.auth.util.AuthContext;
import com.hrms.core.common.Result;
import com.hrms.core.common.security.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.PrintWriter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证拦截器
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 鉴权开关（默认 true，仅测试环境可设为 false）
     * 生产环境必须为 true，否则存在安全风险
     */
    @Value("${auth.enabled:true}")
    private boolean authEnabled;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 【鉴权开关】如果 auth.enabled=false（仅测试环境），直接放行
        if (!authEnabled) {
            return true;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();

        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equals(method)) {
            return true;
        }

        // 放行登录接口、刷新token接口和健康检查（兼容 context-path）
        if (path.equals("/auth/login") || path.equals("/api/auth/login") 
                || path.endsWith("/auth/login")
                || path.equals("/auth/refresh") || path.equals("/api/auth/refresh")
                || path.endsWith("/auth/refresh")
                || path.startsWith("/actuator/")) {
            return true;
        }

        // 从请求头读取 token
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeErrorResponse(response, Result.error(401, "未授权，请先登录"));
            return false;
        }

        String token = authHeader.substring(7);

        // 校验 JWT token 是否有效
        if (!jwtUtil.validateToken(token)) {
            writeErrorResponse(response, Result.error(401, "token 无效或已过期"));
            return false;
        }

        // 从 JWT 中获取 userId
        Long userId = jwtUtil.getUserId(token);
        if (userId == null) {
            writeErrorResponse(response, Result.error(401, "token 无效或已过期"));
            return false;
        }

        // 从 JWT 中获取 roleCode（优先使用 JWT 中的角色信息）
        String jwtRoleCode = jwtUtil.getRoleCode(token);
        List<String> roleCodes;

        if (jwtRoleCode != null && !jwtRoleCode.isEmpty()) {
            // 如果 JWT 中包含 roleCode，直接使用
            roleCodes = List.of(jwtRoleCode);
        } else {
            // 如果 JWT 中没有 roleCode，从数据库查询（兼容性处理）
            QueryWrapper<UserRole> userRoleWrapper = new QueryWrapper<>();
            userRoleWrapper.eq("user_id", userId);
            List<UserRole> userRoles = userRoleMapper.selectList(userRoleWrapper);

            roleCodes = userRoles.stream()
                    .map(ur -> {
                        Role role = roleMapper.selectById(ur.getRoleId());
                        return role != null ? role.getCode() : null;
                    })
                    .filter(code -> code != null)
                    .collect(Collectors.toList());
        }

        // 存入请求上下文
        AuthContext.setUserId(userId);
        AuthContext.setRoles(roleCodes);

        // 角色鉴权
        if (!checkPermission(method, path, roleCodes)) {
            writeErrorResponse(response, Result.error(403, "FORBIDDEN"));
            return false;
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 清理 ThreadLocal
        AuthContext.clear();
    }

    /**
     * 检查权限
     * @param method HTTP 方法
     * @param path 请求路径
     * @param roleCodes 用户角色列表
     * @return true 有权限，false 无权限
     */
    private boolean checkPermission(String method, String path, List<String> roleCodes) {
        // 写操作：POST/PUT/DELETE 仅 ADMIN
        if ("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method)) {
            return roleCodes.contains("ADMIN");
        }

        // 读操作：GET ADMIN/USER 都可
        if ("GET".equals(method)) {
            return roleCodes.contains("ADMIN") || roleCodes.contains("USER");
        }

        // 其他方法默认拒绝
        return false;
    }

    private void writeErrorResponse(HttpServletResponse response, Result<?> result) throws Exception {
        int statusCode = result.getCode() != null ? result.getCode() : 401;
        response.setStatus(statusCode);
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter writer = response.getWriter();
        ObjectMapper mapper = new ObjectMapper();
        writer.write(mapper.writeValueAsString(result));
        writer.flush();
    }
}

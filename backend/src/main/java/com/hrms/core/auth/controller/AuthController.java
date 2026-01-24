package com.hrms.core.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hrms.core.auth.dto.LoginRequest;
import com.hrms.core.auth.dto.LoginResponse;
import com.hrms.core.auth.dto.RefreshRequest;
import com.hrms.core.auth.dto.RefreshResponse;
import com.hrms.core.auth.entity.Role;
import com.hrms.core.auth.entity.User;
import com.hrms.core.auth.entity.UserRole;
import com.hrms.core.auth.mapper.RoleMapper;
import com.hrms.core.auth.mapper.UserRoleMapper;
import com.hrms.core.auth.service.RefreshTokenService;
import com.hrms.core.auth.service.UserService;
import com.hrms.core.auth.dto.MenuItemVO;
import com.hrms.core.auth.util.AuthContext;
import com.hrms.core.auth.util.MenuDefinitions;
import com.hrms.core.common.Result;
import com.hrms.core.common.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        // 1. 查询用户
        QueryWrapper<User> userWrapper = new QueryWrapper<>();
        userWrapper.eq("username", request.getUsername());
        User user = userService.getOne(userWrapper);

        // 2. 校验用户存在
        if (user == null) {
            return Result.error("用户名或密码错误");
        }

        // 3. 校验状态
        if (user.getStatus() == null || user.getStatus() != 1) {
            return Result.error("用户已被禁用");
        }

        // 4. 校验密码（暂不加密）
        if (!user.getPassword().equals(request.getPassword())) {
            return Result.error("用户名或密码错误");
        }

        // 5. 查询用户角色
        QueryWrapper<UserRole> userRoleWrapper = new QueryWrapper<>();
        userRoleWrapper.eq("user_id", user.getId());
        List<UserRole> userRoles = userRoleMapper.selectList(userRoleWrapper);

        List<LoginResponse.RoleInfo> roles = userRoles.stream()
                .map(ur -> {
                    Role role = roleMapper.selectById(ur.getRoleId());
                    if (role != null) {
                        LoginResponse.RoleInfo roleInfo = new LoginResponse.RoleInfo();
                        roleInfo.setId(role.getId());
                        roleInfo.setCode(role.getCode());
                        roleInfo.setName(role.getName());
                        return roleInfo;
                    }
                    return null;
                })
                .filter(roleInfo -> roleInfo != null)
                .collect(Collectors.toList());

        // 6. 获取角色代码（取第一个角色，若无则为空字符串）
        String roleCode = roles.isEmpty() ? "" : roles.get(0).getCode();

        // 7. 生成 JWT accessToken
        String accessToken = jwtUtil.generateToken(user.getId(), user.getUsername(), roleCode);

        // 8. 生成 refreshToken
        String refreshToken = refreshTokenService.generateRefreshToken(user.getId(), roleCode);

        // 9. 构建响应
        LoginResponse response = new LoginResponse();
        response.setToken(accessToken);        // 兼容字段，值等于 accessToken
        response.setAccessToken(accessToken); // JWT Access Token
        response.setRefreshToken(refreshToken); // Refresh Token

        LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo();
        userInfo.setId(user.getId());
        userInfo.setUsername(user.getUsername());
        userInfo.setRoles(roles);
        response.setUser(userInfo);

        return Result.success(response);
    }

    @PostMapping("/logout")
    public Result<String> logout() {
        // TODO: 实现登出逻辑
        return Result.success("登出成功");
    }

    @PostMapping("/refresh")
    public Result<RefreshResponse> refresh(@RequestBody RefreshRequest request) {
        // 1. 校验 refreshToken 参数
        if (request == null || request.getRefreshToken() == null || request.getRefreshToken().trim().isEmpty()) {
            return Result.error(400, "refreshToken 不能为空");
        }

        String oldRefreshToken = request.getRefreshToken();

        // 2. 校验 refreshToken 是否有效
        if (!refreshTokenService.validateRefreshToken(oldRefreshToken)) {
            return Result.error(401, "refreshToken 无效或已过期");
        }

        // 3. 获取 refreshToken 记录
        RefreshTokenService.RefreshTokenRecord record = refreshTokenService.getRecord(oldRefreshToken);
        if (record == null) {
            return Result.error(401, "refreshToken 无效或已过期");
        }

        // 4. 生成新的 accessToken（JWT）
        String newAccessToken = jwtUtil.generateToken(record.getUserId(), null, record.getRoleCode());

        // 5. 生成新的 refreshToken（轮换）
        String newRefreshToken = refreshTokenService.generateRefreshToken(record.getUserId(), record.getRoleCode());

        // 6. 立即撤销旧 refreshToken（实现 rotation，降低泄漏风险）
        refreshTokenService.revoke(oldRefreshToken);

        // 7. 构建响应
        RefreshResponse response = new RefreshResponse();
        response.setToken(newAccessToken);        // 兼容字段，值等于 accessToken
        response.setAccessToken(newAccessToken);  // 新的 JWT Access Token
        response.setRefreshToken(newRefreshToken); // 新的 Refresh Token（轮换后）

        return Result.success(response);
    }

    @GetMapping("/menu")
    public Result<List<MenuItemVO>> getMenu() {
        // 从请求上下文获取角色
        List<String> roles = AuthContext.getRoles();

        List<MenuItemVO> menus;
        if (roles == null || roles.isEmpty()) {
            // roles 为空：返回最小菜单（仅 dashboard）
            MenuItemVO dashboard = new MenuItemVO();
            dashboard.setPath("/dashboard");
            dashboard.setName("Dashboard");
            dashboard.setTitle("首页");
            dashboard.setIcon("House");
            dashboard.setOrder(1);
            menus = new ArrayList<>();
            menus.add(dashboard);
        } else {
            // 根据角色过滤菜单
            menus = MenuDefinitions.getMenusByRoles(roles);
        }

        return Result.success(menus);
    }
}


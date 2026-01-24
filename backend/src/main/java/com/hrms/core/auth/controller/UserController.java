package com.hrms.core.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hrms.core.auth.dto.AssignRoleRequest;
import com.hrms.core.auth.entity.Role;
import com.hrms.core.auth.entity.User;
import com.hrms.core.auth.entity.UserRole;
import com.hrms.core.auth.mapper.RoleMapper;
import com.hrms.core.auth.service.UserRoleService;
import com.hrms.core.auth.service.UserService;
import com.hrms.core.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRoleService userRoleService;

    @Autowired
    private RoleMapper roleMapper;

    @GetMapping("/list")
    public Result<List<User>> list() {
        List<User> list = userService.list(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                .orderByAsc(User::getId)
        );
        return Result.success(list);
    }

    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        User user = userService.getById(id);
        return Result.success(user);
    }

    @PostMapping
    public Result<String> save(@RequestBody User user) {
        user.setCreateTime(java.time.LocalDateTime.now());
        user.setUpdateTime(java.time.LocalDateTime.now());
        userService.save(user);
        return Result.success("保存成功");
    }

    @PutMapping
    public Result<String> update(@RequestBody User user) {
        user.setUpdateTime(java.time.LocalDateTime.now());
        userService.updateById(user);
        return Result.success("更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        // 第一版：物理删除（sys_user 表无 deleted 字段，后续可增强为逻辑删除）
        userService.removeById(id);
        return Result.success("删除成功");
    }

    @GetMapping("/{id}/role")
    public Result<String> getUserRole(@PathVariable Long id) {
        // 查询用户角色关联
        QueryWrapper<UserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", id);
        List<UserRole> userRoles = userRoleService.list(wrapper);

        if (userRoles.isEmpty()) {
            return Result.success(null);
        }

        // 获取第一个角色（单角色版）
        UserRole userRole = userRoles.get(0);
        Role role = roleMapper.selectById(userRole.getRoleId());
        
        if (role == null) {
            return Result.success(null);
        }

        return Result.success(role.getCode());
    }

    @PostMapping("/{id}/role")
    @Transactional
    public Result<String> assignRole(@PathVariable Long id, @RequestBody AssignRoleRequest request) {
        // 1. 校验角色代码是否存在
        QueryWrapper<Role> roleWrapper = new QueryWrapper<>();
        roleWrapper.eq("code", request.getRoleCode());
        Role role = roleMapper.selectOne(roleWrapper);

        if (role == null) {
            return Result.error(400, "角色不存在");
        }

        // 2. 删除该用户原有的所有角色关联
        QueryWrapper<UserRole> deleteWrapper = new QueryWrapper<>();
        deleteWrapper.eq("user_id", id);
        userRoleService.remove(deleteWrapper);

        // 3. 插入新的角色关联
        UserRole userRole = new UserRole();
        userRole.setUserId(id);
        userRole.setRoleId(role.getId());
        userRoleService.save(userRole);

        return Result.success("角色分配成功");
    }
}


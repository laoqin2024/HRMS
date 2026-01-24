package com.hrms.core.auth.dto;

import lombok.Data;

/**
 * 分配角色请求 DTO
 */
@Data
public class AssignRoleRequest {
    /**
     * 角色代码（ADMIN/USER）
     */
    private String roleCode;
}

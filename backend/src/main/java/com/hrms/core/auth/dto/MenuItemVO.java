package com.hrms.core.auth.dto;

import lombok.Data;
import java.util.List;

/**
 * 菜单项 VO
 */
@Data
public class MenuItemVO {
    /**
     * 路由路径
     */
    private String path;

    /**
     * 菜单名称（用于路由匹配）
     */
    private String name;

    /**
     * 菜单标题（显示文本）
     */
    private String title;

    /**
     * 图标（字符串，如 "House", "User" 等）
     */
    private String icon;

    /**
     * 排序顺序（数字，用于排序）
     */
    private Integer order;

    /**
     * 子菜单（用于二级菜单）
     */
    private List<MenuItemVO> children;
}

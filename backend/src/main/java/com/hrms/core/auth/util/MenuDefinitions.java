package com.hrms.core.auth.util;

import com.hrms.core.auth.dto.MenuItemVO;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 菜单定义类
 */
public class MenuDefinitions {

    /**
     * 获取所有菜单
     * @return 菜单列表
     */
    public static List<MenuItemVO> getAllMenus() {
        List<MenuItemVO> menus = new ArrayList<>();

        // 首页
        MenuItemVO dashboard = new MenuItemVO();
        dashboard.setPath("/dashboard");
        dashboard.setName("Dashboard");
        dashboard.setTitle("首页");
        dashboard.setIcon("House");
        dashboard.setOrder(1);
        menus.add(dashboard);

        // 用户管理
        MenuItemVO user = new MenuItemVO();
        user.setPath("/user");
        user.setName("User");
        user.setTitle("用户管理");
        user.setIcon("User");
        user.setOrder(2);
        menus.add(user);

        // 部门管理
        MenuItemVO department = new MenuItemVO();
        department.setPath("/department");
        department.setName("Department");
        department.setTitle("部门管理");
        department.setIcon("OfficeBuilding");
        department.setOrder(3);
        menus.add(department);

        // 岗位管理
        MenuItemVO position = new MenuItemVO();
        position.setPath("/position");
        position.setName("Position");
        position.setTitle("岗位管理");
        position.setIcon("Briefcase");
        position.setOrder(4);
        menus.add(position);

        // 员工管理
        MenuItemVO employee = new MenuItemVO();
        employee.setPath("/employee");
        employee.setName("Employee");
        employee.setTitle("员工管理");
        employee.setIcon("Avatar");
        employee.setOrder(5);
        menus.add(employee);

        return menus;
    }

    /**
     * 根据角色获取菜单（角色过滤）
     * @param roles 用户角色列表
     * @return 过滤后的菜单列表（按 order 排序）
     */
    public static List<MenuItemVO> getMenusByRoles(List<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return new ArrayList<>();
        }

        List<MenuItemVO> allMenus = getAllMenus();
        Set<String> allowedPaths = new HashSet<>();

        // 遍历角色，收集允许的菜单路径（取并集）
        for (String role : roles) {
            if ("ADMIN".equals(role)) {
                // ADMIN：返回全部菜单
                return allMenus.stream()
                        .sorted(Comparator.comparing(MenuItemVO::getOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                        .collect(Collectors.toList());
            } else if ("USER".equals(role)) {
                // USER：只返回 Dashboard + Employee
                allowedPaths.add("/dashboard");
                allowedPaths.add("/employee");
            }
        }

        // 过滤菜单并按 order 排序
        return allMenus.stream()
                .filter(menu -> allowedPaths.contains(menu.getPath()))
                .sorted(Comparator.comparing(MenuItemVO::getOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }
}

package com.hrms.core.common.util;

import com.hrms.core.common.enums.EmployeeEnums;

/**
 * 枚举 Label 注入工具类
 * 统一处理枚举 code → label 的转换，减少 Service 层重复代码
 * 
 * 使用示例：
 * <pre>
 * EmployeeVO vo = new EmployeeVO();
 * BeanUtils.copyProperties(employee, vo);
 * EnumLabelUtil.injectEmployeeEnumLabels(employee, vo);
 * </pre>
 * 
 * @author HRMS Team
 * @since V3.0.6
 */
public class EnumLabelUtil {
    
    /**
     * 为 EmployeeVO 注入所有枚举 label 字段
     * 
     * @param source 源实体（Employee）
     * @param target 目标 VO（EmployeeVO）
     */
    public static void injectEmployeeEnumLabels(Object source, Object target) {
        try {
            // 使用反射获取 source 的枚举字段值
            java.lang.reflect.Method getGender = source.getClass().getMethod("getGender");
            java.lang.reflect.Method getEmploymentType = source.getClass().getMethod("getEmploymentType");
            java.lang.reflect.Method getStatus = source.getClass().getMethod("getStatus");
            
            Integer gender = (Integer) getGender.invoke(source);
            Integer employmentType = (Integer) getEmploymentType.invoke(source);
            Integer status = (Integer) getStatus.invoke(source);
            
            // 使用反射设置 target 的 *Name 字段
            java.lang.reflect.Method setGenderName = target.getClass().getMethod("setGenderName", String.class);
            java.lang.reflect.Method setEmploymentTypeName = target.getClass().getMethod("setEmploymentTypeName", String.class);
            java.lang.reflect.Method setStatusName = target.getClass().getMethod("setStatusName", String.class);
            
            setGenderName.invoke(target, EmployeeEnums.Gender.labelOf(gender));
            setEmploymentTypeName.invoke(target, EmployeeEnums.EmploymentType.labelOf(employmentType));
            setStatusName.invoke(target, EmployeeEnums.EmployeeStatus.labelOf(status));
            
        } catch (Exception e) {
            // 静默失败，不影响主流程（字段可能不存在）
            // 生产环境可记录日志
        }
    }
    
    /**
     * 通用枚举 label 获取方法
     * 
     * @param enumClass 枚举类（必须有 labelOf(Integer) 静态方法）
     * @param code 枚举 code
     * @param fallback 默认值
     * @return label 或 fallback
     */
    public static String labelOf(Class<?> enumClass, Integer code, String fallback) {
        if (code == null) {
            return fallback;
        }
        
        try {
            java.lang.reflect.Method labelOfMethod = enumClass.getMethod("labelOf", Integer.class);
            Object result = labelOfMethod.invoke(null, code);
            return result != null ? result.toString() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }
    
    /**
     * 性别 label（快捷方法）
     */
    public static String genderLabel(Integer code) {
        return EmployeeEnums.Gender.labelOf(code);
    }
    
    /**
     * 用工类型 label（快捷方法）
     */
    public static String employmentTypeLabel(Integer code) {
        return EmployeeEnums.EmploymentType.labelOf(code);
    }
    
    /**
     * 员工状态 label（快捷方法）
     */
    public static String employeeStatusLabel(Integer code) {
        return EmployeeEnums.EmployeeStatus.labelOf(code);
    }
}

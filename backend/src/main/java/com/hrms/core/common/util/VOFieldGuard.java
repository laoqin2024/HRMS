package com.hrms.core.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;

/**
 * VO 字段护栏工具类（仅开发环境生效）
 * 
 * 目的：防止接口输出中出现已收敛的历史字段名（如 departmentId、idCardNo）
 * 策略：开发环境检测到禁止字段时抛出异常，生产环境仅记录警告日志
 * 
 * @author HRMS Team
 * @since V3.0.9
 */
@Component
public class VOFieldGuard {
    
    private static final Logger log = LoggerFactory.getLogger(VOFieldGuard.class);
    
    /**
     * ObjectMapper Holder（用于静态方法访问 Spring 管理的 Bean）
     */
    private static ObjectMapper objectMapper;
    
    @Autowired
    private ObjectMapper injectedObjectMapper;
    
    @PostConstruct
    public void init() {
        objectMapper = injectedObjectMapper;
        log.debug("[VOFieldGuard] ObjectMapper injected successfully");
    }
    
    /**
     * 获取 ObjectMapper 实例（带空值检查）
     */
    private static ObjectMapper getObjectMapper() {
        if (objectMapper == null) {
            throw new IllegalStateException(
                "[VOFieldGuard] ObjectMapper not initialized. " +
                "Please ensure Spring context is fully started and JacksonConfig is loaded."
            );
        }
        return objectMapper;
    }
    
    /**
     * Employee VO 禁止输出的字段名（黑名单）
     */
    private static final List<String> EMPLOYEE_FORBIDDEN_FIELDS = Arrays.asList(
        "departmentId",  // 已收敛为 deptId
        "idCardNo",      // 已收敛为 idCard
        "dept_id",       // 下划线风格，禁止输出
        "id_card",       // 下划线风格，禁止输出
        "employment_type", // 下划线风格，禁止输出
        "hire_date",     // 下划线风格，禁止输出
        "birth_date"     // 下划线风格，禁止输出
    );
    
    /**
     * 检查单个 VO 对象是否包含禁止字段（仅开发环境生效）
     * 
     * @param vo VO 对象
     * @param environment Spring Environment（用于判断是否为开发环境）
     */
    public static void checkEmployeeVO(Object vo, Environment environment) {
        if (vo == null) {
            return;
        }
        
        // 仅开发环境执行检查
        if (!isDevEnvironment(environment)) {
            return;
        }
        
        try {
            // 将 VO 转换为 JSON 字符串
            String json = getObjectMapper().writeValueAsString(vo);
            
            // 检查是否包含禁止字段
            for (String forbiddenField : EMPLOYEE_FORBIDDEN_FIELDS) {
                if (json.contains("\"" + forbiddenField + "\"")) {
                    String errorMsg = String.format(
                        "❌ EmployeeVO contains forbidden fields: %s\n" +
                        "请检查 EmployeeVO 是否重新添加了该字段，或 convertToVO() 是否使用了不安全的字段拷贝。\n" +
                        "当前 JSON: %s",
                        forbiddenField, json
                    );
                    
                    // 开发环境：记录 error 日志并返回 500
                    log.error(errorMsg);
                    throw new IllegalStateException("EmployeeVO contains forbidden fields: " + forbiddenField + ", check mapping");
                }
            }
            
        } catch (IllegalStateException e) {
            // 重新抛出护栏异常
            throw e;
        } catch (Exception e) {
            // JSON 序列化失败，记录日志但不中断
            log.warn("VO 字段护栏检查失败（JSON 序列化异常）：{}", e.getMessage());
        }
    }
    
    /**
     * 检查 VO 列表是否包含禁止字段（仅开发环境生效）
     * 
     * @param voList VO 列表
     * @param environment Spring Environment
     */
    public static void checkEmployeeVOList(List<?> voList, Environment environment) {
        if (voList == null || voList.isEmpty()) {
            return;
        }
        
        // 仅开发环境执行检查
        if (!isDevEnvironment(environment)) {
            return;
        }
        
        try {
            // 将 VO 列表转换为 JSON 字符串
            String json = getObjectMapper().writeValueAsString(voList);
            
            // 检查是否包含禁止字段
            for (String forbiddenField : EMPLOYEE_FORBIDDEN_FIELDS) {
                if (json.contains("\"" + forbiddenField + "\"")) {
                    String errorMsg = String.format(
                        "❌ EmployeeVO contains forbidden fields: %s\n" +
                        "请检查 EmployeeVO 是否重新添加了该字段，或 convertToVO() 是否使用了不安全的字段拷贝。\n" +
                        "当前列表大小: %d",
                        forbiddenField, voList.size()
                    );
                    
                    // 开发环境：记录 error 日志并返回 500
                    log.error(errorMsg);
                    throw new IllegalStateException("EmployeeVO contains forbidden fields: " + forbiddenField + ", check mapping");
                }
            }
            
        } catch (IllegalStateException e) {
            // 重新抛出护栏异常
            throw e;
        } catch (Exception e) {
            // JSON 序列化失败，记录日志但不中断
            log.warn("VO 字段护栏检查失败（JSON 序列化异常）：{}", e.getMessage());
        }
    }
    
    /**
     * 判断是否为开发环境
     * 
     * @param environment Spring Environment
     * @return true 表示开发环境，false 表示生产环境
     */
    private static boolean isDevEnvironment(Environment environment) {
        if (environment == null) {
            // 无法判断环境时，默认为生产环境（保守策略）
            return false;
        }
        
        // 检查 spring.profiles.active 是否包含 dev
        String[] activeProfiles = environment.getActiveProfiles();
        for (String profile : activeProfiles) {
            if ("dev".equalsIgnoreCase(profile) || "development".equalsIgnoreCase(profile)) {
                return true;
            }
        }
        
        // 如果没有激活的 profile，检查默认 profile
        if (activeProfiles.length == 0) {
            String[] defaultProfiles = environment.getDefaultProfiles();
            for (String profile : defaultProfiles) {
                if ("dev".equalsIgnoreCase(profile) || "development".equalsIgnoreCase(profile)) {
                    return true;
                }
            }
        }
        
        // 兜底：检查 server.port 是否为 8080（开发环境常用端口）
        String port = environment.getProperty("server.port");
        if ("8080".equals(port)) {
            return true;
        }
        
        return false;
    }
}

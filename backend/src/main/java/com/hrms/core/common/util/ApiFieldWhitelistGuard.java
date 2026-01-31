package com.hrms.core.common.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Set;

/**
 * API 接口字段白名单护栏
 * 
 * 目的：防止接口输出中出现禁止字段（如 departmentId、idCardNo）
 * 策略：
 * - dev 环境：检测到禁止字段时抛出异常，强制修复
 * - prod 环境：检测到禁止字段时仅记录日志，不中断服务
 * 
 * 使用示例：
 * <pre>
 * Set<String> forbiddenKeys = Set.of("departmentId", "idCardNo");
 * ApiFieldWhitelistGuard.assertNoForbiddenKeys(voList, forbiddenKeys, "/employee/list", environment);
 * </pre>
 * 
 * @author HRMS Team
 * @since V3.0.9
 */
@Component
public class ApiFieldWhitelistGuard {
    
    private static final Logger log = LoggerFactory.getLogger(ApiFieldWhitelistGuard.class);
    
    /**
     * ObjectMapper Holder（用于静态方法访问 Spring 管理的 Bean）
     */
    private static ObjectMapper objectMapper;
    
    @Autowired
    private ObjectMapper injectedObjectMapper;
    
    @PostConstruct
    public void init() {
        objectMapper = injectedObjectMapper;
        log.debug("[ApiFieldWhitelistGuard] ObjectMapper injected successfully");
    }
    
    /**
     * 获取 ObjectMapper 实例（带空值检查）
     */
    private static ObjectMapper getObjectMapper() {
        if (objectMapper == null) {
            throw new IllegalStateException(
                "[ApiFieldWhitelistGuard] ObjectMapper not initialized. " +
                "Please ensure Spring context is fully started and JacksonConfig is loaded."
            );
        }
        return objectMapper;
    }
    
    /**
     * 断言对象中不包含禁止字段
     * 
     * @param voOrList VO 对象或 VO 列表
     * @param forbiddenKeys 禁止字段集合（如 {"departmentId", "idCardNo"}）
     * @param context 上下文信息（如接口路径 "/employee/list"）
     * @param environment Spring Environment（用于判断是否为开发环境）
     * @throws IllegalStateException 开发环境下检测到禁止字段时抛出
     */
    public static void assertNoForbiddenKeys(Object voOrList, Set<String> forbiddenKeys, String context, Environment environment) {
        if (voOrList == null || forbiddenKeys == null || forbiddenKeys.isEmpty()) {
            return;
        }
        
        // 判断是否为开发环境
        boolean isDev = isDevEnvironment(environment);
        
        try {
            // 将对象转换为 JSON 字符串
            String json = getObjectMapper().writeValueAsString(voOrList);
            
            // 检查是否包含禁止字段
            for (String forbiddenKey : forbiddenKeys) {
                if (json.contains("\"" + forbiddenKey + "\"")) {
                    String errorMsg = String.format(
                        "[ApiFieldWhitelistGuard] Forbidden field detected in %s: '%s'\n" +
                        "请检查 VO 是否重新添加了该字段，或 Service 映射是否使用了不安全的字段拷贝。\n" +
                        "详见文档：docs/API_FIELD_WHITELIST_RULES.md",
                        context, forbiddenKey
                    );
                    
                    if (isDev) {
                        // 开发环境：抛出异常，强制修复
                        log.error(errorMsg);
                        throw new IllegalStateException("Forbidden field detected: " + forbiddenKey + " in " + context);
                    } else {
                        // 生产环境：仅记录日志，不中断服务
                        log.error(errorMsg);
                    }
                }
            }
            
        } catch (IllegalStateException e) {
            // 重新抛出护栏异常
            throw e;
        } catch (Exception e) {
            // JSON 序列化失败，记录日志但不中断
            log.warn("[ApiFieldWhitelistGuard] 字段检查失败（JSON 序列化异常）：{}", e.getMessage());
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

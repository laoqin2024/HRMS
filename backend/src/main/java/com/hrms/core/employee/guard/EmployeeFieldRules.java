package com.hrms.core.employee.guard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrms.core.employee.contract.EmployeeFieldContract;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Employee 保存接口字段规则守护者（薄壳，转发到 SSOT）
 * 
 * 设计变更（V3.1.0）：
 * - 本类不再维护字段清单（ALLOWLIST / DENYLIST 已删除）
 * - 所有字段规则从 EmployeeFieldContract（SSOT）读取
 * - 本类仅作为兼容层，转发调用到 SSOT
 * 
 * 目的：防止前端/外部提交非法字段，导致字段漂移、历史包袱、不可控
 * 
 * 使用方式：
 * <pre>
 * // Controller 中调用
 * String rawJson = request.getReader().lines().collect(Collectors.joining());
 * ValidationResult result = EmployeeFieldRules.validateRequestJson(rawJson);
 * if (!result.isValid()) {
 *     return Result.error(400, result.getErrorMessage());
 * }
 * </pre>
 * 
 * @author HRMS Team
 * @since V3.1.0
 * @deprecated 建议直接使用 EmployeeFieldContract，本类仅作为兼容层
 */
public class EmployeeFieldRules {
    
    private static final Logger log = LoggerFactory.getLogger(EmployeeFieldRules.class);
    
    /**
     * 白名单字段（已废弃，从 SSOT 读取）
     * 
     * @deprecated 使用 EmployeeFieldContract.writableKeys()
     */
    @Deprecated
    public static final Set<String> ALLOWLIST = EmployeeFieldContract.writableKeys();
    
    /**
     * 黑名单字段（已废弃，从 SSOT 读取）
     * 
     * @deprecated 使用 EmployeeFieldContract.forbiddenKeys()
     */
    @Deprecated
    public static final Set<String> DENYLIST = EmployeeFieldContract.forbiddenKeys();
    
    /**
     * 验证请求 JSON 字段（转发到 SSOT）
     * 
     * @param rawJson 原始 JSON 字符串
     * @return 验证结果
     */
    public static ValidationResult validateRequestJson(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return ValidationResult.error("请求体不能为空");
        }
        
        try {
            // 解析 JSON 为 Map
            ObjectMapper mapper = new ObjectMapper();
            @SuppressWarnings("unchecked")
            Map<String, Object> requestMap = mapper.readValue(rawJson, Map.class);
            
            return validateRequestFields(requestMap.keySet());
        } catch (Exception e) {
            log.error("解析请求 JSON 失败：{}", e.getMessage());
            return ValidationResult.error("请求 JSON 格式错误：" + e.getMessage());
        }
    }
    
    /**
     * 验证请求字段集合（转发到 SSOT）
     * 
     * @param requestFields 请求中的字段集合
     * @return 验证结果
     */
    public static ValidationResult validateRequestFields(Set<String> requestFields) {
        if (requestFields == null || requestFields.isEmpty()) {
            return ValidationResult.success();
        }
        
        // 转发到 SSOT 进行验证
        EmployeeFieldContract.ValidationResult ssotResult = EmployeeFieldContract.validateWrite(requestFields);
        
        // 转换结果格式（兼容旧接口）
        if (ssotResult.isValid()) {
            log.debug("[EmployeeFieldRules] 字段验证通过，共 {} 个字段", requestFields.size());
            return ValidationResult.success();
        } else {
            log.warn("[EmployeeFieldRules] 检测到非法字段：{}", ssotResult.getIllegalKeys());
            // 修改文档指向为新文档
            String message = ssotResult.getMessage().replace("docs/EMPLOYEE_FIELD_RULES.md", "docs/EMPLOYEE_FIELD_CONTRACT.md");
            return ValidationResult.error(message);
        }
    }
    
    /**
     * 验证结果
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;
        
        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }
        
        public static ValidationResult success() {
            return new ValidationResult(true, null);
        }
        
        public static ValidationResult error(String errorMessage) {
            return new ValidationResult(false, errorMessage);
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}

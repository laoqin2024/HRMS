package com.hrms.core.employee.contract;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Employee 字段契约（单一事实源 SSOT）
 * 
 * 设计原则：
 * - 所有字段规则只在此处定义一次
 * - Controller / Guard / Test / Doc 全部从此读取
 * - 新增或删除字段，只改此文件
 * - 如果有人绕过规则，测试必须失败
 * 
 * 字段作用域：
 * - WRITE: 保存接口允许写入（入参白名单）
 * - READ_ONLY: 只能出现在返回结果中（输出字段，禁止写入）
 * - FORBIDDEN: 禁止出现（历史兼容字段、下划线风格等）
 * 
 * 核心规则（永久禁止）：
 * - deptId：WRITE（唯一允许的部门字段）
 * - departmentId：FORBIDDEN（永久禁止，已收敛为 deptId）
 * - idCard：WRITE（唯一允许的身份证字段）
 * - idCardNo：FORBIDDEN（永久禁止，已收敛为 idCard）
 * 
 * @author HRMS Team
 * @since V3.1.0
 */
public class EmployeeFieldContract {
    
    /**
     * 字段作用域
     */
    public enum FieldScope {
        /**
         * 可写入字段（保存接口白名单）
         */
        WRITE,
        
        /**
         * 只读字段（输出字段，禁止写入）
         */
        READ_ONLY,
        
        /**
         * 禁止字段（历史兼容字段、下划线风格等）
         */
        FORBIDDEN
    }
    
    /**
     * Employee 字段定义
     */
    public enum EmployeeField {
        
        // ===== 基础信息（可写入） =====
        ID("id", FieldScope.WRITE, "员工 ID（更新时必填，新增时为空）"),
        EMPLOYEE_NO("employeeNo", FieldScope.WRITE, "员工工号"),
        NAME("name", FieldScope.WRITE, "姓名"),
        GENDER("gender", FieldScope.WRITE, "性别（0-未知，1-男，2-女）"),
        ID_CARD("idCard", FieldScope.WRITE, "身份证号"),
        BIRTH_DATE("birthDate", FieldScope.WRITE, "出生日期"),
        PHONE("phone", FieldScope.WRITE, "手机号"),
        EMAIL("email", FieldScope.WRITE, "邮箱"),
        ADDRESS("address", FieldScope.WRITE, "地址"),
        
        // ===== 户籍信息（可写入） =====
        HUKOU_PROVINCE("hukouProvince", FieldScope.WRITE, "户籍省份"),
        HUKOU_CITY("hukouCity", FieldScope.WRITE, "户籍城市"),
        HUKOU_DISTRICT("hukouDistrict", FieldScope.WRITE, "户籍区县"),
        HUKOU_ADDRESS_DETAIL("hukouAddressDetail", FieldScope.WRITE, "户籍详细地址"),
        HUKOU_POSTAL_CODE("hukouPostalCode", FieldScope.WRITE, "户籍邮编"),
        
        // ===== 现居信息（可写入） =====
        RESIDENCE_PROVINCE("residenceProvince", FieldScope.WRITE, "现居省份"),
        RESIDENCE_CITY("residenceCity", FieldScope.WRITE, "现居城市"),
        RESIDENCE_DISTRICT("residenceDistrict", FieldScope.WRITE, "现居区县"),
        RESIDENCE_ADDRESS_DETAIL("residenceAddressDetail", FieldScope.WRITE, "现居详细地址"),
        RESIDENCE_POSTAL_CODE("residencePostalCode", FieldScope.WRITE, "现居邮编"),
        
        // ===== 联系人信息（可写入） =====
        MAILING_ADDRESS("mailingAddress", FieldScope.WRITE, "邮寄地址"),
        EMERGENCY_CONTACT_NAME("emergencyContactName", FieldScope.WRITE, "紧急联系人姓名"),
        EMERGENCY_CONTACT_PHONE("emergencyContactPhone", FieldScope.WRITE, "紧急联系人电话"),
        EMERGENCY_CONTACT_ADDRESS("emergencyContactAddress", FieldScope.WRITE, "紧急联系人地址"),
        
        // ===== 工作信息（可写入） =====
        DEPT_ID("deptId", FieldScope.WRITE, "部门 ID（唯一允许的部门字段）"),
        POSITION_ID("positionId", FieldScope.WRITE, "职位 ID"),
        SUPERVISOR_ID("supervisorId", FieldScope.WRITE, "上级 ID"),
        HIRE_DATE("hireDate", FieldScope.WRITE, "入职日期"),
        EMPLOYMENT_TYPE("employmentType", FieldScope.WRITE, "用工类型（1-全职，2-兼职，3-实习，4-外包，5-劳务派遣）"),
        STATUS("status", FieldScope.WRITE, "员工状态（1-在职，2-试用，3-停薪留职，4-离职）"),
        RESIGN_DATE("resignDate", FieldScope.WRITE, "离职日期"),
        WORK_LOCATION("workLocation", FieldScope.WRITE, "工作地点"),
        
        // ===== 学历信息（可写入） =====
        EDUCATION("education", FieldScope.WRITE, "学历（0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士）"),
        MARITAL_STATUS("maritalStatus", FieldScope.WRITE, "婚姻状况（0-未知，1-未婚，2-已婚，3-离异，4-丧偶）"),
        GRADUATION_SCHOOL("graduationSchool", FieldScope.WRITE, "毕业学校"),
        GRADUATION_DATE("graduationDate", FieldScope.WRITE, "毕业日期"),
        MAJOR("major", FieldScope.WRITE, "专业"),
        
        // ===== 备注（可写入） =====
        REMARK("remark", FieldScope.WRITE, "备注"),
        
        // ===== 输出派生字段（只读，禁止写入） =====
        GENDER_NAME("genderName", FieldScope.READ_ONLY, "性别名称（由后端计算）"),
        EMPLOYMENT_TYPE_NAME("employmentTypeName", FieldScope.READ_ONLY, "用工类型名称（由后端计算）"),
        STATUS_NAME("statusName", FieldScope.READ_ONLY, "员工状态名称（由后端计算）"),
        EDUCATION_NAME("educationName", FieldScope.READ_ONLY, "学历名称（由后端计算）"),
        MARITAL_STATUS_NAME("maritalStatusName", FieldScope.READ_ONLY, "婚姻状况名称（由后端计算）"),
        AGE("age", FieldScope.READ_ONLY, "年龄（由 birthDate 计算）"),
        
        // ===== 系统字段（只读，禁止写入） =====
        CREATE_TIME("createTime", FieldScope.READ_ONLY, "创建时间（由后端自动设置）"),
        UPDATE_TIME("updateTime", FieldScope.READ_ONLY, "更新时间（由后端自动设置）"),
        
        // ===== 历史兼容字段（永久禁止） =====
        DEPARTMENT_ID("departmentId", FieldScope.FORBIDDEN, "永久禁止，已收敛为 deptId"),
        ID_CARD_NO("idCardNo", FieldScope.FORBIDDEN, "永久禁止，已收敛为 idCard"),
        
        // ===== 下划线风格字段（禁止使用） =====
        DEPT_ID_UNDERSCORE("dept_id", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        POSITION_ID_UNDERSCORE("position_id", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        SUPERVISOR_ID_UNDERSCORE("supervisor_id", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        HIRE_DATE_UNDERSCORE("hire_date", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        EMPLOYMENT_TYPE_UNDERSCORE("employment_type", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        BIRTH_DATE_UNDERSCORE("birth_date", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        ID_CARD_UNDERSCORE("id_card", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        EMPLOYEE_NO_UNDERSCORE("employee_no", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        WORK_LOCATION_UNDERSCORE("work_location", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        RESIGN_DATE_UNDERSCORE("resign_date", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        GRADUATION_DATE_UNDERSCORE("graduation_date", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        GRADUATION_SCHOOL_UNDERSCORE("graduation_school", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        MARITAL_STATUS_UNDERSCORE("marital_status", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        EMERGENCY_CONTACT_NAME_UNDERSCORE("emergency_contact_name", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        EMERGENCY_CONTACT_PHONE_UNDERSCORE("emergency_contact_phone", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        EMERGENCY_CONTACT_ADDRESS_UNDERSCORE("emergency_contact_address", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        HUKOU_PROVINCE_UNDERSCORE("hukou_province", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        HUKOU_CITY_UNDERSCORE("hukou_city", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        HUKOU_DISTRICT_UNDERSCORE("hukou_district", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        HUKOU_ADDRESS_DETAIL_UNDERSCORE("hukou_address_detail", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        HUKOU_POSTAL_CODE_UNDERSCORE("hukou_postal_code", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        RESIDENCE_PROVINCE_UNDERSCORE("residence_province", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        RESIDENCE_CITY_UNDERSCORE("residence_city", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        RESIDENCE_DISTRICT_UNDERSCORE("residence_district", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        RESIDENCE_ADDRESS_DETAIL_UNDERSCORE("residence_address_detail", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        RESIDENCE_POSTAL_CODE_UNDERSCORE("residence_postal_code", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        MAILING_ADDRESS_UNDERSCORE("mailing_address", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        CREATE_TIME_UNDERSCORE("create_time", FieldScope.FORBIDDEN, "下划线风格，禁止使用"),
        UPDATE_TIME_UNDERSCORE("update_time", FieldScope.FORBIDDEN, "下划线风格，禁止使用");
        
        private final String jsonKey;
        private final FieldScope scope;
        private final String desc;
        
        EmployeeField(String jsonKey, FieldScope scope, String desc) {
            this.jsonKey = jsonKey;
            this.scope = scope;
            this.desc = desc;
        }
        
        public String getJsonKey() {
            return jsonKey;
        }
        
        public FieldScope getScope() {
            return scope;
        }
        
        public String getDesc() {
            return desc;
        }
    }
    
    // ===== 静态工具方法（供 Controller / Guard / Test 使用） =====
    
    /**
     * 获取所有可写入字段（保存接口白名单）
     */
    public static Set<String> writableKeys() {
        return Arrays.stream(EmployeeField.values())
                .filter(field -> field.scope == FieldScope.WRITE)
                .map(EmployeeField::getJsonKey)
                .collect(Collectors.toSet());
    }
    
    /**
     * 获取所有只读字段（输出字段，禁止写入）
     */
    public static Set<String> readOnlyKeys() {
        return Arrays.stream(EmployeeField.values())
                .filter(field -> field.scope == FieldScope.READ_ONLY)
                .map(EmployeeField::getJsonKey)
                .collect(Collectors.toSet());
    }
    
    /**
     * 获取所有禁止字段（黑名单）
     */
    public static Set<String> forbiddenKeys() {
        return Arrays.stream(EmployeeField.values())
                .filter(field -> field.scope == FieldScope.FORBIDDEN)
                .map(EmployeeField::getJsonKey)
                .collect(Collectors.toSet());
    }
    
    /**
     * 获取所有可读字段（接口输出允许出现的字段：WRITE + READ_ONLY）
     */
    public static Set<String> readableResponseKeys() {
        return Arrays.stream(EmployeeField.values())
                .filter(field -> field.scope == FieldScope.WRITE || field.scope == FieldScope.READ_ONLY)
                .map(EmployeeField::getJsonKey)
                .collect(Collectors.toSet());
    }
    
    /**
     * 验证写入字段（保存接口入参校验）
     * 
     * @param requestKeys 请求中的字段集合
     * @return 验证结果
     */
    public static ValidationResult validateWrite(Set<String> requestKeys) {
        if (requestKeys == null || requestKeys.isEmpty()) {
            return ValidationResult.success();
        }
        
        Set<String> writableKeys = writableKeys();
        Set<String> forbiddenKeys = forbiddenKeys();
        Set<String> readOnlyKeys = readOnlyKeys();
        
        // 1. 检查禁止字段（优先级最高）
        Set<String> foundForbiddenKeys = requestKeys.stream()
                .filter(forbiddenKeys::contains)
                .collect(Collectors.toSet());
        
        if (!foundForbiddenKeys.isEmpty()) {
            String message = String.format(
                "请求包含禁止字段: %s。这些字段不允许使用，请检查请求参数。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                String.join(", ", foundForbiddenKeys)
            );
            return ValidationResult.error(message, foundForbiddenKeys);
        }
        
        // 2. 检查只读字段（不允许写入）
        Set<String> foundReadOnlyKeys = requestKeys.stream()
                .filter(readOnlyKeys::contains)
                .collect(Collectors.toSet());
        
        if (!foundReadOnlyKeys.isEmpty()) {
            String message = String.format(
                "请求包含只读字段: %s。这些字段由后端自动计算，不允许写入。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                String.join(", ", foundReadOnlyKeys)
            );
            return ValidationResult.error(message, foundReadOnlyKeys);
        }
        
        // 3. 检查非白名单字段（默认拒绝）
        Set<String> illegalKeys = requestKeys.stream()
                .filter(key -> !writableKeys.contains(key))
                .collect(Collectors.toSet());
        
        if (!illegalKeys.isEmpty()) {
            String message = String.format(
                "请求包含非法字段: %s。只允许提交白名单字段，详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                String.join(", ", illegalKeys)
            );
            return ValidationResult.error(message, illegalKeys);
        }
        
        // 4. 验证通过
        return ValidationResult.success();
    }
    
    /**
     * 验证输出字段（接口返回值校验）
     * 
     * @param responseKeys 响应中的字段集合
     * @return 验证结果
     */
    public static ValidationResult validateResponse(Set<String> responseKeys) {
        if (responseKeys == null || responseKeys.isEmpty()) {
            return ValidationResult.success();
        }
        
        Set<String> forbiddenKeys = forbiddenKeys();
        
        // 检查禁止字段（重点：departmentId、idCardNo 等不得出现）
        Set<String> foundForbiddenKeys = responseKeys.stream()
                .filter(forbiddenKeys::contains)
                .collect(Collectors.toSet());
        
        if (!foundForbiddenKeys.isEmpty()) {
            String message = String.format(
                "响应包含禁止字段: %s。请检查 EmployeeVO 映射逻辑。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                String.join(", ", foundForbiddenKeys)
            );
            return ValidationResult.error(message, foundForbiddenKeys);
        }
        
        // 验证通过
        return ValidationResult.success();
    }
    
    /**
     * 获取所有字段（按作用域分组）
     */
    public static Map<FieldScope, List<EmployeeField>> getFieldsByScope() {
        return Arrays.stream(EmployeeField.values())
                .collect(Collectors.groupingBy(EmployeeField::getScope));
    }
    
    /**
     * 验证结果
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String message;
        private final Set<String> illegalKeys;
        
        private ValidationResult(boolean valid, String message, Set<String> illegalKeys) {
            this.valid = valid;
            this.message = message;
            this.illegalKeys = illegalKeys;
        }
        
        public static ValidationResult success() {
            return new ValidationResult(true, null, Collections.emptySet());
        }
        
        public static ValidationResult error(String message, Set<String> illegalKeys) {
            return new ValidationResult(false, message, illegalKeys);
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public String getMessage() {
            return message;
        }
        
        public Set<String> getIllegalKeys() {
            return illegalKeys;
        }
    }
}

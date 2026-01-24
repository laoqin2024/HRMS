package com.hrms.core.common.enums;

/**
 * 员工相关枚举定义
 * 统一管理性别、用工类型、员工状态的 code 和 label
 */
public class EmployeeEnums {
    
    /**
     * 性别枚举
     */
    public enum Gender {
        UNKNOWN(0, "未知"),
        MALE(1, "男"),
        FEMALE(2, "女");
        
        private final int code;
        private final String label;
        
        Gender(int code, String label) {
            this.code = code;
            this.label = label;
        }
        
        public int getCode() {
            return code;
        }
        
        public String getLabel() {
            return label;
        }
        
        /**
         * 根据 code 获取枚举
         */
        public static Gender fromCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (Gender gender : values()) {
                if (gender.code == code) {
                    return gender;
                }
            }
            return null;
        }
        
        /**
         * 根据 code 获取 label
         */
        public static String labelOf(Integer code) {
            if (code == null) {
                return "未知";
            }
            Gender gender = fromCode(code);
            return gender != null ? gender.label : "未知";
        }
    }
    
    /**
     * 用工类型枚举
     */
    public enum EmploymentType {
        FULL_TIME(1, "全职"),
        PART_TIME(2, "兼职"),
        INTERN(3, "实习"),
        OUTSOURCING(4, "外包"),
        LABOR_DISPATCH(5, "劳务派遣");
        
        private final int code;
        private final String label;
        
        EmploymentType(int code, String label) {
            this.code = code;
            this.label = label;
        }
        
        public int getCode() {
            return code;
        }
        
        public String getLabel() {
            return label;
        }
        
        /**
         * 根据 code 获取枚举
         */
        public static EmploymentType fromCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (EmploymentType type : values()) {
                if (type.code == code) {
                    return type;
                }
            }
            return null;
        }
        
        /**
         * 根据 code 获取 label
         */
        public static String labelOf(Integer code) {
            if (code == null) {
                return "未知";
            }
            EmploymentType type = fromCode(code);
            return type != null ? type.label : "未知";
        }
    }
    
    /**
     * 员工状态枚举
     */
    public enum EmployeeStatus {
        ON_JOB(1, "在职"),
        PROBATION(2, "试用"),
        UNPAID_LEAVE(3, "停薪留职"),
        RESIGNED(4, "离职");
        
        private final int code;
        private final String label;
        
        EmployeeStatus(int code, String label) {
            this.code = code;
            this.label = label;
        }
        
        public int getCode() {
            return code;
        }
        
        public String getLabel() {
            return label;
        }
        
        /**
         * 根据 code 获取枚举
         */
        public static EmployeeStatus fromCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (EmployeeStatus status : values()) {
                if (status.code == code) {
                    return status;
                }
            }
            return null;
        }
        
        /**
         * 根据 code 获取 label
         */
        public static String labelOf(Integer code) {
            if (code == null) {
                return "未知";
            }
            EmployeeStatus status = fromCode(code);
            return status != null ? status.label : "未知";
        }
    }
    
    /**
     * 学历枚举
     */
    public enum Education {
        UNKNOWN(0, "未知"),
        JUNIOR_HIGH(1, "初中及以下"),
        SENIOR_HIGH(2, "高中/中专"),
        COLLEGE(3, "大专"),
        BACHELOR(4, "本科"),
        MASTER(5, "硕士"),
        DOCTOR(6, "博士");
        
        private final int code;
        private final String label;
        
        Education(int code, String label) {
            this.code = code;
            this.label = label;
        }
        
        public int getCode() {
            return code;
        }
        
        public String getLabel() {
            return label;
        }
        
        /**
         * 根据 code 获取枚举
         */
        public static Education fromCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (Education edu : values()) {
                if (edu.code == code) {
                    return edu;
                }
            }
            return null;
        }
        
        /**
         * 根据 code 获取 label
         */
        public static String labelOf(Integer code) {
            if (code == null) {
                return "未知";
            }
            Education edu = fromCode(code);
            return edu != null ? edu.label : "未知";
        }
    }
    
    /**
     * 婚姻状况枚举
     */
    public enum MaritalStatus {
        UNKNOWN(0, "未知"),
        SINGLE(1, "未婚"),
        MARRIED(2, "已婚"),
        DIVORCED(3, "离异"),
        WIDOWED(4, "丧偶");
        
        private final int code;
        private final String label;
        
        MaritalStatus(int code, String label) {
            this.code = code;
            this.label = label;
        }
        
        public int getCode() {
            return code;
        }
        
        public String getLabel() {
            return label;
        }
        
        /**
         * 根据 code 获取枚举
         */
        public static MaritalStatus fromCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (MaritalStatus status : values()) {
                if (status.code == code) {
                    return status;
                }
            }
            return null;
        }
        
        /**
         * 根据 code 获取 label
         */
        public static String labelOf(Integer code) {
            if (code == null) {
                return "未知";
            }
            MaritalStatus status = fromCode(code);
            return status != null ? status.label : "未知";
        }
    }
}

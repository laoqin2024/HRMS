-- HRMS Core 数据库迁移脚本 v2.0 (2026-01-17)
-- 功能：新增角色表、用户角色关联表，初始化角色数据
-- 说明：本脚本可重复执行，如果表已存在则跳过，如果角色数据已存在则跳过

USE hrms_db;

-- ============================================
-- 创建 sys_role 表（角色表）
-- ============================================

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    code VARCHAR(50) NOT NULL UNIQUE COMMENT '角色编码',
    name VARCHAR(100) NOT NULL COMMENT '角色名称',
    status INT DEFAULT 1 COMMENT '状态：1-启用，0-禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ============================================
-- 创建 sys_user_role 表（用户角色关联表）
-- ============================================

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    PRIMARY KEY (user_id, role_id),
    INDEX idx_user_id (user_id),
    INDEX idx_role_id (role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ============================================
-- 初始化角色数据
-- ============================================

-- 插入 ADMIN 角色（如果不存在）
INSERT IGNORE INTO sys_role (code, name, status) VALUES ('ADMIN', '管理员', 1);

-- 插入 USER 角色（如果不存在）
INSERT IGNORE INTO sys_role (code, name, status) VALUES ('USER', '普通用户', 1);

-- 迁移完成
SELECT 'Migration v2.0 completed: sys_role and sys_user_role tables created, initial roles inserted or already exist.' AS result;

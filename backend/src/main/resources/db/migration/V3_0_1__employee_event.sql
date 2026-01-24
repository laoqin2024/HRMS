-- HRMS Core 数据库迁移脚本 V3.0.1 (2026-01-20)
-- 功能：创建员工异动事件表 sys_employee_event
-- 说明：记录员工入职/调岗/离职等异动事件，包含变更前后快照

USE hrms_db;

-- 创建员工异动事件表
CREATE TABLE IF NOT EXISTS sys_employee_event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    employee_id BIGINT NOT NULL COMMENT '员工ID',
    event_type TINYINT NOT NULL COMMENT '事件类型：1-入职，2-调岗，3-离职',
    effective_date DATE NOT NULL COMMENT '生效日期',
    before_snapshot TEXT NULL COMMENT '变更前快照JSON',
    after_snapshot TEXT NULL COMMENT '变更后快照JSON',
    reason VARCHAR(255) NULL COMMENT '异动原因',
    remark VARCHAR(500) NULL COMMENT '备注',
    operator_id BIGINT NULL COMMENT '操作人ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_employee_id (employee_id),
    INDEX idx_event_type (event_type),
    INDEX idx_effective_date (effective_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工异动事件表';

-- 迁移完成
SELECT 'Migration V3.0.1 completed: sys_employee_event table created.' AS result;

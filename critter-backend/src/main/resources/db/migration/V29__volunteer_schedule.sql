-- ============================================================
-- V29 志愿者周排班（FR-V-04 排班与缺勤）
--
-- 背景：
--   志愿者登记每周可服务时段，形成周排班表；缺勤记录沿用
--   task_signup.absent。连续三次缺勤由服务层将志愿者置为
--   SUSPENDED（暂停接单），申诉经管理员审核后恢复 ACTIVE。
--
-- 口径：
--   * week_start 为该周周一日期；slot 为可服务时段标识。
--   * 同一志愿者同一周同一时段唯一。
--   * volunteer.status 新增 SUSPENDED 取值；volunteer 表无 CHECK
--     约束，状态扩展由后端枚举与服务层保证。
-- ============================================================
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS volunteer_schedule (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    week_start DATE NOT NULL,
    slot VARCHAR(16) NOT NULL,
    note VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_schedule_user_week_slot (user_id, week_start, slot),
    KEY idx_schedule_week (week_start),
    CONSTRAINT fk_vs_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '志愿者周排班';

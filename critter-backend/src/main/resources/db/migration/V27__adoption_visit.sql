-- ============================================================
-- V27 认养人探视预约（FR-C-06 认养人权益）
--
-- 背景：
--   生效认养人可预约到校园探望所认养动物；预约单挂在生效认养单下，
--   由动物管理员审批。关系终止/到期后不再受理新预约（服务层校验）。
--
-- 口径：
--   * status：PENDING 待审批 / APPROVED 已通过 / REJECTED 已拒绝 / COMPLETED 已完成
--   * planned_at 为预约到场时间；note 为认养人留言；review_note 为审批备注。
--   * 与既有 visit（医疗巡诊记录）语义不同，不复用。
-- ============================================================
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS adoption_visit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    adoption_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    animal_code VARCHAR(20) NOT NULL,
    planned_at DATETIME NOT NULL,
    note VARCHAR(255) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    reviewer_id BIGINT NULL,
    reviewed_at DATETIME NULL,
    review_note VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_av_adoption (adoption_id, status),
    KEY idx_av_user (user_id, planned_at),
    CONSTRAINT fk_av_adoption FOREIGN KEY (adoption_id) REFERENCES adoption (id),
    CONSTRAINT fk_av_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT ck_av_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '认养人探视预约';

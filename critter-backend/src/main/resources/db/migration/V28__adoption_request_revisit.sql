-- ============================================================
-- V28 离校领养申请与三次回访（FR-C-07 领养申请与回访）
--
-- 背景：
--   与云认养（adoption，资助关系）不同，领养是动物离校进入家庭。
--   申请人须提交监护人同意与居住说明；材料齐备才进入审核队列，
--   审核通过后登记领养，离校后按 1~3 轮登记回访记录。
--
-- 口径：
--   * adoption_request.status：PENDING_AUDIT 待审核 / APPROVED 已通过待领养 /
--     REJECTED 已驳回 / ADOPTED 已领养离校。
--   * guardian_consent 监护人同意标记；housing_note 居住条件说明。
--   * adoption_revisit.round 取值 1~3，同一申请单轮次唯一。
-- ============================================================
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS adoption_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_no VARCHAR(24) NOT NULL,
    animal_id BIGINT NOT NULL,
    animal_code VARCHAR(20) NOT NULL,
    applicant_id BIGINT NOT NULL,
    guardian_consent TINYINT(1) NOT NULL DEFAULT 0,
    housing_note VARCHAR(500) NULL,
    contact VARCHAR(32) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING_AUDIT',
    auditor_id BIGINT NULL,
    audit_reason VARCHAR(255) NULL,
    decided_at DATETIME NULL,
    adopted_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_request_no (request_no),
    KEY idx_ar_applicant (applicant_id, status),
    KEY idx_ar_animal (animal_id, status),
    CONSTRAINT fk_ar_animal FOREIGN KEY (animal_id) REFERENCES animal (id),
    CONSTRAINT fk_ar_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (id),
    CONSTRAINT ck_ar_status CHECK (status IN ('PENDING_AUDIT', 'APPROVED', 'REJECTED', 'ADOPTED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '离校领养申请';

CREATE TABLE IF NOT EXISTS adoption_revisit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_id BIGINT NOT NULL,
    round INT NOT NULL,
    visited_at DATETIME NOT NULL,
    result_note VARCHAR(500) NOT NULL,
    reporter_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_revisit_request_round (request_id, round),
    KEY idx_revisit_request (request_id),
    CONSTRAINT fk_revisit_request FOREIGN KEY (request_id) REFERENCES adoption_request (id),
    CONSTRAINT fk_revisit_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id),
    CONSTRAINT ck_revisit_round CHECK (round BETWEEN 1 AND 3)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '领养回访记录';

-- ============================================================
-- V35 认养探视表合并口径
--
-- 背景：V27（本分支）与 V34（main 的 P2 收口）都使用 adoption_visit，
-- 但列与状态枚举不同。以 V27 为已落库基线，补齐 main 需要的
-- visit_date / time_slot / review_reason / decided_at，并把状态
-- 约束放宽为两边并集，避免任一侧写入被 CHECK 拦截。
-- ============================================================
SET NAMES utf8mb4;

ALTER TABLE adoption_visit
    ADD COLUMN visit_date DATE NULL AFTER adoption_id,
    ADD COLUMN time_slot VARCHAR(16) NULL AFTER visit_date,
    ADD COLUMN review_reason VARCHAR(255) NULL AFTER reviewer_id,
    ADD COLUMN decided_at DATETIME NULL AFTER review_reason;

UPDATE adoption_visit
SET visit_date = DATE(planned_at),
    time_slot = DATE_FORMAT(planned_at, '%H:%i')
WHERE visit_date IS NULL AND planned_at IS NOT NULL;

ALTER TABLE adoption_visit DROP CHECK ck_av_status;

ALTER TABLE adoption_visit
    ADD CONSTRAINT ck_adoption_visit_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED', 'CANCELED'));

ALTER TABLE adoption_visit
    ADD KEY idx_visit_adoption (adoption_id, visit_date, status),
    ADD KEY idx_visit_pending (status, visit_date);

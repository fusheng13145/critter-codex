-- ============================================================
-- V36 探视表兼容 main 分支的预约写入
--
-- 背景：V27 的 adoption_visit 把 user_id / animal_code / planned_at
-- 设为 NOT NULL；main 的 POST /adoptions/{no}/visits 只写
-- visit_date / time_slot / note。两套实现合并后，main 的预约会
-- 因缺列直接失败。这里把 V27 专属列放宽为可空，保留旧接口字段。
-- ============================================================
SET NAMES utf8mb4;

ALTER TABLE adoption_visit
    MODIFY COLUMN user_id BIGINT NULL,
    MODIFY COLUMN animal_code VARCHAR(20) NULL,
    MODIFY COLUMN planned_at DATETIME NULL;

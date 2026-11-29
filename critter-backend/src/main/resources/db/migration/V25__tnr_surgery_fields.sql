-- ============================================================
-- V25 手术与绝育记录结构化字段（FR-M-02）
--
-- 背景：
--   早期手术/绝育信息只落在 TNR 节点备注与附件，术式、医院、耳标、
--   观察期无法检索与复核。本次在 tnr_node 表补充四个可空列，仅
--   SURGERY（手术）节点填写；其余节点保持为空。
--
-- 口径：
--   * surgery_procedure 术式（公猫去势 / 母猫卵巢子宫摘除 / 其他外科）
--   * hospital         合作医院或救助机构
--   * ear_tag          耳标号 / 耳标标记（剪耳位置编号）
--   * observation_until 观察期截止日（手术后续观察到何时）
--   * 术前/术后照片仍复用 file_ids；绝育完成标记沿用 animal.neutered。
--   * 注：列名避开 MySQL 保留字 procedure，采用 surgery_procedure。
-- ============================================================
SET NAMES utf8mb4;

SET @ddl = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE tnr_node ADD COLUMN surgery_procedure VARCHAR(64) NULL COMMENT ''术式（公猫去势/母猫绝育等）'' AFTER note',
    'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'tnr_node' AND column_name = 'surgery_procedure');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE tnr_node ADD COLUMN hospital VARCHAR(128) NULL COMMENT ''合作医院/机构'' AFTER surgery_procedure',
    'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'tnr_node' AND column_name = 'hospital');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE tnr_node ADD COLUMN ear_tag VARCHAR(32) NULL COMMENT ''耳标号/耳标标记'' AFTER hospital',
    'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'tnr_node' AND column_name = 'ear_tag');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE tnr_node ADD COLUMN observation_until DATE NULL COMMENT ''观察期截止日'' AFTER ear_tag',
    'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'tnr_node' AND column_name = 'observation_until');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 毛色按适用动物类别分组：字典项新增 category（CAT/DOG/OTHER，NULL 表示通用、各类别可用）。
-- 同时重整 ANIMAL_COLOR：剔除“黄色短毛（毛长质感）”“橘猫（俗称）”等非毛色项，
-- 按猫 / 犬 / 其他细化规范花色；通用基础色保留 NULL，供各类别共用。
-- 存量档案已使用的 key（BLACK/WHITE/CALICO/ORANGE_WHITE/TABBY/YELLOW）均在新清单内保留映射。

SET NAMES utf8mb4;

-- 1. sys_dict 增加适用类别列（幂等）
SET @ddl = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE sys_dict ADD COLUMN category VARCHAR(16) NULL COMMENT ''适用动物类别 CAT/DOG/OTHER，NULL 为通用'' AFTER dict_label',
    'DO 0')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'sys_dict' AND column_name = 'category');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 重整毛色字典：清掉旧的扁平清单后按类别重插
DELETE FROM sys_dict WHERE dict_type = 'ANIMAL_COLOR';

INSERT INTO sys_dict (dict_type, dict_key, dict_label, category, sort_no, enabled) VALUES
-- 通用：各类别共用
('ANIMAL_COLOR', 'BLACK',       '纯黑',     NULL,  1, 1),
('ANIMAL_COLOR', 'WHITE',       '纯白',     NULL,  2, 1),
('ANIMAL_COLOR', 'BLUE',        '灰蓝',     NULL,  3, 1),
('ANIMAL_COLOR', 'OTHER',       '其他',     NULL, 99, 1),
-- 猫
('ANIMAL_COLOR', 'ORANGE',      '橘色',     'CAT', 1, 1),
('ANIMAL_COLOR', 'ORANGE_WHITE','橘白',     'CAT', 2, 1),
('ANIMAL_COLOR', 'TABBY',       '狸花',     'CAT', 3, 1),
('ANIMAL_COLOR', 'CALICO',      '三花',     'CAT', 4, 1),
('ANIMAL_COLOR', 'TORTIE',      '玳瑁',     'CAT', 5, 1),
('ANIMAL_COLOR', 'BLACK_WHITE', '黑白',     'CAT', 6, 1),
('ANIMAL_COLOR', 'SILVER',     '银渐层',   'CAT', 7, 1),
-- 犬
('ANIMAL_COLOR', 'YELLOW',      '黄棕',     'DOG', 1, 1),
('ANIMAL_COLOR', 'BLACK_TAN',   '黑棕',     'DOG', 2, 1),
('ANIMAL_COLOR', 'BROWN',       '棕褐',     'DOG', 3, 1),
('ANIMAL_COLOR', 'MERLE',       '陨石花斑', 'DOG', 4, 1),
('ANIMAL_COLOR', 'YELLOW_WHITE','黄白花',   'DOG', 5, 1),
-- 其他动物
('ANIMAL_COLOR', 'DARK',        '深色',     'OTHER', 1, 1),
('ANIMAL_COLOR', 'LIGHT',       '浅色',     'OTHER', 2, 1),
('ANIMAL_COLOR', 'MIXED',       '杂色',     'OTHER', 3, 1);

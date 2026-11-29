-- 注册信息补齐：学校（school）与学院（dept）分列。
-- 学校为独立资料字段；学院沿用现有 dept 列。历史账号 school 暂为空，可在个人中心补填。

ALTER TABLE sys_user
    ADD COLUMN school VARCHAR(64) NULL COMMENT '学校' AFTER dept;

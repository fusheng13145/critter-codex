-- M-04 疫苗与用药计划：健康记录类型纳入用药（MEDICATION）。
-- 原约束 ck_health_type 仅含 VACCINE/DEWORM/WEIGHT/HISTORY，先删除再按新枚举重建。
ALTER TABLE health_record DROP CHECK ck_health_type;
ALTER TABLE health_record
    ADD CONSTRAINT ck_health_type CHECK (type IN ('VACCINE', 'DEWORM', 'MEDICATION', 'WEIGHT', 'HISTORY'));

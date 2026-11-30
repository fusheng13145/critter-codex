-- ============================================================================
-- 青檐万灵册 · P2 收口演示数据（增量、可重复执行）
--
-- 覆盖：领养交接与 7/30/90 天回访、志愿排班/报名/签到/缺勤、认养人专属动态
-- 与探视预约、疫苗与用药计划、志愿暂停申诉。
--
-- 约定：
--   * 仅用于本机演示库 critter_codex；
--   * 开头清理本脚本负责的四组表，避免重复执行堆数据；
--   * 时间以 2026-11-29 为基准，排班覆盖本周与下周；
--   * 账号 7（2023019001）补一条生效认养，便于学生视角验收“认养人专属页”。
-- ============================================================================

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 一、清理本脚本范围
-- ----------------------------------------------------------------------------
DELETE FROM handover_followup;
DELETE FROM animal_handover;
DELETE FROM volunteer_shift_signup;
DELETE FROM volunteer_shift;
DELETE FROM volunteer_appeal;
DELETE FROM adoption_post;
DELETE FROM adoption_visit;
DELETE FROM care_plan;

DELETE FROM adoption WHERE adoption_no = 'AD20261129007';
UPDATE animal SET adopted = 0 WHERE code = 'CAT-2026-001';

-- ----------------------------------------------------------------------------
-- 二、给演示学生 7 补一条生效认养（猫屋季度守护）
-- ----------------------------------------------------------------------------
INSERT INTO adoption
    (adoption_no, user_id, animal_id, animal_code, plan_id, amount, period,
     start_date, end_date, status, auditor_id, audit_reason, contact,
     promise_accepted_at, created_at, created_by, remark)
SELECT 'AD20261129007', 7, a.id, a.code, 3, 9000, 'QUARTER',
       '2026-09-01', '2027-03-01', 'ACTIVE', 2, '演示数据：材料齐全，审核通过',
       '2023019001@stu.just.edu.cn', '2026-09-01 10:00:00', NOW(), 2,
       '演示数据：学生 7 的生效认养，用于认养人专属页验收'
FROM animal a
WHERE a.code = 'CAT-2026-001';

UPDATE animal SET adopted = 1 WHERE code = 'CAT-2026-001';

-- ----------------------------------------------------------------------------
-- 三、认养人专属动态与探视（adoption_post / adoption_visit）
-- ----------------------------------------------------------------------------
INSERT INTO adoption_post (adoption_id, author_id, title, content, created_at, created_by)
SELECT a.id, 7, '年糕最近很爱晒太阳', '这几天午后都在中心湖东岸的矮墙上趴着，精神和食欲都不错。', '2026-11-20 18:30:00', 7
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_post (adoption_id, author_id, title, content, created_at, created_by)
SELECT a.id, 7, '本周体重记录', '这周称重 4.2kg，比上月稳定；志愿同学帮忙补了驱虫记录。', '2026-11-24 19:10:00', 7
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_post (adoption_id, author_id, title, content, created_at, created_by)
SELECT a.id, 7, '猫屋垫子已更换', '周末把旧垫子洗晒后换上了新垫，年糕已经先躺上去试过了。', '2026-11-27 16:40:00', 7
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_post (adoption_id, author_id, title, content, created_at, created_by)
SELECT a.id, 7, '十二月探视安排', '计划 12 月 12 日下午去看年糕，已经提交探视预约，等管理员确认。', '2026-11-29 09:20:00', 7
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_post (adoption_id, author_id, title, content, created_at, created_by)
SELECT a.id, 4, '阿灰的近况', '阿灰最近散步很积极，早晚各一次，精神状态稳定。', '2026-11-25 20:00:00', 4
FROM adoption a WHERE a.adoption_no = 'AD20261121001';

INSERT INTO adoption_post (adoption_id, author_id, title, content, created_at, created_by)
SELECT a.id, 5, '球球的周末', '球球周末在院子里追了一会儿落叶，回来后睡得很沉。', '2026-11-26 21:15:00', 5
FROM adoption a WHERE a.adoption_no = 'AD20261121002';

-- 用户 7 的探视：待审 / 已通过 / 已驳回 / 已取消，覆盖四种状态
INSERT INTO adoption_visit
    (adoption_id, visit_date, time_slot, user_id, animal_code, planned_at,
     note, status, reviewer_id, review_reason, decided_at, created_by, created_at)
SELECT a.id, DATE '2026-12-05', '09:00-11:00', a.user_id, a.animal_code,
       '2026-12-05 09:00:00', '想看看年糕最近的体重变化', 'PENDING',
       NULL, NULL, NULL, 7, '2026-11-28 10:00:00'
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_visit
    (adoption_id, visit_date, time_slot, user_id, animal_code, planned_at,
     note, status, reviewer_id, review_reason, decided_at, created_by, created_at)
SELECT a.id, DATE '2026-12-12', '15:00-17:00', a.user_id, a.animal_code,
       '2026-12-12 15:00:00', '带新垫子和猫抓板过去', 'APPROVED',
       2, '同意，请在猫屋区域探视', '2026-11-28 15:00:00', 7, '2026-11-27 09:30:00'
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_visit
    (adoption_id, visit_date, time_slot, user_id, animal_code, planned_at,
     note, status, reviewer_id, review_reason, decided_at, created_by, created_at)
SELECT a.id, DATE '2026-11-18', '10:00-12:00', a.user_id, a.animal_code,
       '2026-11-18 10:00:00', '临时想过去看看', 'REJECTED',
       2, '当天猫屋消毒，暂不开放探视', '2026-11-17 17:00:00', 7, '2026-11-17 12:00:00'
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

INSERT INTO adoption_visit
    (adoption_id, visit_date, time_slot, user_id, animal_code, planned_at,
     note, status, reviewer_id, review_reason, decided_at, created_by, created_at)
SELECT a.id, DATE '2026-11-22', '14:00-16:00', a.user_id, a.animal_code,
       '2026-11-22 14:00:00', '当天课程冲突，取消预约', 'CANCELED',
       NULL, NULL, NULL, 7, '2026-11-21 09:00:00'
FROM adoption a WHERE a.adoption_no = 'AD20261129007';

-- 管理员待审池再补两条其他认养单，方便后台“探视预约”页签演示
INSERT INTO adoption_visit
    (adoption_id, visit_date, time_slot, user_id, animal_code, planned_at,
     note, status, reviewer_id, review_reason, decided_at, created_by, created_at)
SELECT a.id, DATE '2026-12-06', '10:00-12:00', a.user_id, a.animal_code,
       '2026-12-06 10:00:00', '想带阿灰做一次校外散步', 'PENDING',
       NULL, NULL, NULL, 4, '2026-11-28 14:00:00'
FROM adoption a WHERE a.adoption_no = 'AD20261121001';

INSERT INTO adoption_visit
    (adoption_id, visit_date, time_slot, user_id, animal_code, planned_at,
     note, status, reviewer_id, review_reason, decided_at, created_by, created_at)
SELECT a.id, DATE '2026-11-27', '16:00-18:00', a.user_id, a.animal_code,
       '2026-11-27 16:00:00', '球球适应得很好，申请定期探视', 'APPROVED',
       2, '同意，按预约时段到访', '2026-11-26 10:00:00', 5, '2026-11-25 20:00:00'
FROM adoption a WHERE a.adoption_no = 'AD20261121002';

-- ----------------------------------------------------------------------------
-- 四、志愿排班：本周 + 下周，覆盖开放/关闭/取消与签到/缺勤
-- ----------------------------------------------------------------------------
INSERT INTO volunteer_shift
    (shift_no, title, point_id, shift_date, start_time, end_time, capacity, booked, status, created_by, created_at)
VALUES
('SH20261123001', '东门草坪晨间投喂', 1, '2026-11-23', '08:00:00', '10:00:00', 4, 2, 'OPEN', 2, '2026-11-20 09:00:00'),
('SH20261124002', '图书馆北侧投喂与观察', 2, '2026-11-24', '16:00:00', '18:00:00', 3, 2, 'CLOSED', 2, '2026-11-20 09:00:00'),
('SH20261125003', '学生一食堂清洁', 4, '2026-11-25', '09:00:00', '11:00:00', 5, 1, 'OPEN', 2, '2026-11-20 09:00:00'),
('SH20261126004', '南区宿舍夜间巡查', 5, '2026-11-26', '18:00:00', '20:00:00', 4, 1, 'OPEN', 2, '2026-11-20 09:00:00'),
('SH20261127005', '体育馆西侧转运协助', 6, '2026-11-27', '14:00:00', '16:00:00', 2, 0, 'CANCELED', 2, '2026-11-20 09:00:00'),
('SH20261128006', '中心湖东岸投喂', 8, '2026-11-28', '10:00:00', '12:00:00', 4, 3, 'CLOSED', 2, '2026-11-20 09:00:00'),
('SH20261129007', '北门绿化带猫屋整理', 9, '2026-11-29', '15:00:00', '17:00:00', 5, 1, 'OPEN', 2, '2026-11-20 09:00:00'),
('SH20261130008', '实验楼后投喂', 7, '2026-11-30', '08:30:00', '10:30:00', 3, 1, 'OPEN', 2, '2026-11-27 09:00:00'),
('SH20261201009', '家属区小花园巡查', 12, '2026-12-01', '17:00:00', '19:00:00', 4, 1, 'OPEN', 2, '2026-11-27 09:00:00'),
('SH20261202010', '快递站旁清洁', 11, '2026-12-02', '09:00:00', '11:00:00', 4, 1, 'OPEN', 2, '2026-11-27 09:00:00'),
('SH20261204011', '老校区围墙 TNR 协助', 10, '2026-12-04', '14:00:00', '16:00:00', 3, 1, 'OPEN', 2, '2026-11-27 09:00:00');

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 7, '2026-11-22 20:00:00', '2026-11-23 08:05:00', 0, 2.0, 7
FROM volunteer_shift WHERE shift_no = 'SH20261123001';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 5, '2026-11-22 21:00:00', '2026-11-23 08:02:00', 0, 2.0, 5
FROM volunteer_shift WHERE shift_no = 'SH20261123001';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 5, '2026-11-23 10:00:00', '2026-11-24 16:02:00', 0, 2.0, 5
FROM volunteer_shift WHERE shift_no = 'SH20261124002';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 7, '2026-11-23 10:05:00', NULL, 1, NULL, 7
FROM volunteer_shift WHERE shift_no = 'SH20261124002';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 7, '2026-11-24 09:00:00', NULL, 0, NULL, 7
FROM volunteer_shift WHERE shift_no = 'SH20261125003';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 5, '2026-11-25 08:00:00', NULL, 0, NULL, 5
FROM volunteer_shift WHERE shift_no = 'SH20261126004';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 5, '2026-11-27 18:00:00', '2026-11-28 10:01:00', 0, 2.0, 5
FROM volunteer_shift WHERE shift_no = 'SH20261128006';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 7, '2026-11-27 19:00:00', NULL, 0, NULL, 7
FROM volunteer_shift WHERE shift_no = 'SH20261128006';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 7, '2026-11-28 09:00:00', NULL, 0, NULL, 7
FROM volunteer_shift WHERE shift_no = 'SH20261129007';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 5, '2026-11-28 10:00:00', NULL, 0, NULL, 5
FROM volunteer_shift WHERE shift_no = 'SH20261130008';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 7, '2026-11-28 20:00:00', NULL, 0, NULL, 7
FROM volunteer_shift WHERE shift_no = 'SH20261201009';

INSERT INTO volunteer_shift_signup
    (shift_id, user_id, signed_at, checkin_at, absent, hours, created_by)
SELECT id, 5, '2026-11-29 08:00:00', NULL, 0, NULL, 5
FROM volunteer_shift WHERE shift_no = 'SH20261202010';

INSERT INTO volunteer_appeal
    (user_id, reason, status, reviewer_id, review_reason, decided_at, created_at, created_by)
VALUES (5, '10 月班次与课程冲突，申请恢复接单', 'APPROVED', 2,
        '情况属实，恢复 ACTIVE，缺勤次数清零', '2026-11-10 10:00:00',
        '2026-11-09 09:00:00', 5);

-- 用户 7 已记 1 次缺勤，用于展示“连续缺勤”进度，但不暂停账号
UPDATE volunteer SET absence_streak = 1, total_hours = 2.0 WHERE user_id = 7;
UPDATE volunteer SET total_hours = 24.0 WHERE user_id = 5;

-- ----------------------------------------------------------------------------
-- 五、疫苗与用药计划（照护计划）
-- ----------------------------------------------------------------------------
INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261125001', a.id, 'VACCINE', '猫三联加强针', '1 剂', '2026-11-25', 'PLANNED',
       NULL, NULL, 2, '逾期示例：需尽快补种', '2026-11-10 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-001';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261201002', a.id, 'MEDICATION', '体内驱虫', '半片', '2026-12-01', 'PLANNED',
       NULL, NULL, 2, '到期前 3 天提醒', '2026-11-20 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-002';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261203003', a.id, 'VACCINE', '狂犬疫苗', '1 剂', '2026-12-03', 'PLANNED',
       NULL, NULL, 2, '与绝育术后复查同日', '2026-11-21 09:00:00', 2
FROM animal a WHERE a.code = 'DOG-2026-003';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261206004', a.id, 'MEDICATION', '皮肤外用喷剂', '每日 2 次', '2026-12-06', 'PLANNED',
       NULL, NULL, 2, '观察背部旧伤恢复情况', '2026-11-25 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-004';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261210005', a.id, 'VACCINE', '猫三联首针', '1 剂', '2026-12-10', 'PLANNED',
       NULL, NULL, 2, '新入校幼猫，按流程建档', '2026-11-26 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-020';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261118006', a.id, 'VACCINE', '猫三联第二针', '1 剂', '2026-11-18', 'DONE',
       '接种顺利，无不良反应', '2026-11-18 15:30:00', 2, '已完成示例', '2026-11-01 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-003';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261120007', a.id, 'MEDICATION', '耳螨滴剂', '每日 1 次', '2026-11-20', 'DONE',
       '复查耳道清洁，停药', '2026-11-20 18:00:00', 2, '已完成示例', '2026-11-10 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-005';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261122008', a.id, 'VACCINE', '犬四联加强', '1 剂', '2026-11-22', 'DONE',
       '精神食欲正常', '2026-11-22 11:00:00', 2, '已完成示例', '2026-11-05 09:00:00', 2
FROM animal a WHERE a.code = 'DOG-2026-003';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261128009', a.id, 'MEDICATION', '益生菌调理', '每日 1 包', '2026-11-28', 'CANCELED',
       NULL, NULL, 2, '症状已缓解，取消计划', '2026-11-24 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-010';

INSERT INTO care_plan
    (plan_no, animal_id, type, item_name, dosage, plan_date, status, result,
     completed_at, operator_id, note, created_at, created_by)
SELECT 'CP20261215010', a.id, 'MEDICATION', '体外驱虫滴剂', '1 支', '2026-12-15', 'PLANNED',
       NULL, NULL, 2, '冬季每月一次', '2026-11-28 09:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-030';

-- ----------------------------------------------------------------------------
-- 六、领养交接与 7/30/90 天回访
-- ----------------------------------------------------------------------------
INSERT INTO animal_handover
    (handover_no, animal_id, animal_code, adopter_name, contact, guardian_consent,
     residence_note, status, adopted_at, created_at, created_by)
SELECT 'HO20261110001', a.id, a.code, '陈芋', '13800000001', 1,
       '江苏大学家属区，独立小屋，已备猫砂盆与猫抓板', 'ACTIVE',
       '2026-11-10 10:00:00', '2026-11-10 10:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-020';

SET @h1 = LAST_INSERT_ID();

INSERT INTO handover_followup
    (handover_id, seq_no, due_date, status, result, note, completed_at, operator_id, created_at, created_by)
VALUES
(@h1, 1, '2026-11-17', 'DONE', 'NORMAL', '到家一周适应良好，进食正常', '2026-11-17 18:00:00', 2, '2026-11-10 10:00:00', 2),
(@h1, 2, '2026-12-10', 'PENDING', NULL, NULL, NULL, 2, '2026-11-10 10:00:00', 2),
(@h1, 3, '2027-02-08', 'PENDING', NULL, NULL, NULL, 2, '2026-11-10 10:00:00', 2);

INSERT INTO animal_handover
    (handover_no, animal_id, animal_code, adopter_name, contact, guardian_consent,
     residence_note, status, adopted_at, created_at, created_by)
SELECT 'HO20261020002', a.id, a.code, '苏晚', '13800000002', 1,
       '校外租房，房东同意养宠，已准备航空箱', 'ACTIVE',
       '2026-10-20 15:00:00', '2026-10-20 15:00:00', 2
FROM animal a WHERE a.code = 'CAT-2026-030';

SET @h2 = LAST_INSERT_ID();

INSERT INTO handover_followup
    (handover_id, seq_no, due_date, status, result, note, completed_at, operator_id, created_at, created_by)
VALUES
(@h2, 1, '2026-10-27', 'DONE', 'NORMAL', '第一周适应良好', '2026-10-27 19:00:00', 2, '2026-10-20 15:00:00', 2),
(@h2, 2, '2026-11-19', 'DONE', 'NORMAL', '一个月复查正常，体重稳定', '2026-11-19 16:00:00', 2, '2026-10-20 15:00:00', 2),
(@h2, 3, '2027-01-18', 'PENDING', NULL, NULL, NULL, 2, '2026-10-20 15:00:00', 2);

INSERT INTO animal_handover
    (handover_no, animal_id, animal_code, adopter_name, contact, guardian_consent,
     residence_note, status, adopted_at, created_at, created_by)
SELECT 'HO20260901003', a.id, a.code, '林照野', '13800000003', 1,
       '校园周边家庭，已完成封窗与疫苗核对', 'CLOSED',
       '2026-09-01 09:00:00', '2026-09-01 09:00:00', 2
FROM animal a WHERE a.code = 'DOG-2026-005';

SET @h3 = LAST_INSERT_ID();

INSERT INTO handover_followup
    (handover_id, seq_no, due_date, status, result, note, completed_at, operator_id, created_at, created_by)
VALUES
(@h3, 1, '2026-09-08', 'DONE', 'NORMAL', '第一周适应良好', '2026-09-08 10:00:00', 2, '2026-09-01 09:00:00', 2),
(@h3, 2, '2026-10-01', 'DONE', 'NORMAL', '一个月回访正常', '2026-10-01 10:00:00', 2, '2026-09-01 09:00:00', 2),
(@h3, 3, '2026-11-30', 'DONE', 'NORMAL', '三个月回访完成，交接结案', '2026-11-29 10:00:00', 2, '2026-09-01 09:00:00', 2);

INSERT INTO animal_handover
    (handover_no, animal_id, animal_code, adopter_name, contact, guardian_consent,
     residence_note, status, adopted_at, created_at, created_by)
SELECT 'HO20261127004', a.id, a.code, '周棠', '13800000004', 1,
       '临时寄养后决定退回校园照护点', 'RETURNED',
       '2026-11-27 14:00:00', '2026-11-27 14:00:00', 2
FROM animal a WHERE a.code = 'OTHER-2026-003';

SET @h4 = LAST_INSERT_ID();

INSERT INTO handover_followup
    (handover_id, seq_no, due_date, status, result, note, completed_at, operator_id, created_at, created_by)
VALUES
(@h4, 1, '2026-12-04', 'MISSED', NULL, '交接退回，首轮回访不再执行', NULL, 2, '2026-11-27 14:00:00', 2),
(@h4, 2, '2026-12-27', 'MISSED', NULL, '已退回校园，后续回访关闭', NULL, 2, '2026-11-27 14:00:00', 2),
(@h4, 3, '2027-02-25', 'MISSED', NULL, '已退回校园，后续回访关闭', NULL, 2, '2026-11-27 14:00:00', 2);

-- ----------------------------------------------------------------------------
-- 七、结果核对
-- ----------------------------------------------------------------------------
SELECT 'volunteer_shift' AS table_name, COUNT(*) AS rows_count FROM volunteer_shift
UNION ALL SELECT 'volunteer_shift_signup', COUNT(*) FROM volunteer_shift_signup
UNION ALL SELECT 'volunteer_appeal', COUNT(*) FROM volunteer_appeal
UNION ALL SELECT 'adoption_post', COUNT(*) FROM adoption_post
UNION ALL SELECT 'adoption_visit', COUNT(*) FROM adoption_visit
UNION ALL SELECT 'care_plan', COUNT(*) FROM care_plan
UNION ALL SELECT 'animal_handover', COUNT(*) FROM animal_handover
UNION ALL SELECT 'handover_followup', COUNT(*) FROM handover_followup;

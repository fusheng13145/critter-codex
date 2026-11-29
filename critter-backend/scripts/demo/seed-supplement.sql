-- ============================================================================
-- 青檐万灵册 · 演示数据补充脚本（增量、可重复执行）
--
-- 背景：qywl-demo.sql 覆盖了核心业务（档案 / 项目 / 捐赠 / 支出 / 上报 / 认养 /
-- 医疗 / TNR / 公告 / 消息 / 志愿）。本脚本补齐后期迭代新增、但演示库尚未落数的
-- 功能面：留言、关注、巡查记录、TNR 节点流水、结项追加说明、账号申诉、档案字段
-- 变更历史、档案合并别名、上报结案确认 / 无效标记 / 物种上报、异常捐赠原因、
-- 志愿签到工时。
--
-- 约定：
--   * 仅作用于演示库 critter_codex / critter_codex_dev，不对生产库执行；
--   * 金额单位为“分”；本脚本不改动资金恒等式（不动 VERIFIED 捐赠与 APPROVED 支出）；
--   * 脚本幂等：开头先清理本脚本写入的范围，再重新插入，可重复导入；
--   * 不写入 sys_file（附件元数据）：演示数据不依赖外部图片资源，封面留占位图。
--
-- 账号 id 对照（与 generate_demo_data.py 一致）：
--   1 学生 青檐一号 / 4 学生 陈芋 / 5 学生 苏晚 / 7 学生 青檐一号(2023019001)
--   2 动物管理员 林照野 / 14 动物管理员 周棠 / 15 动物管理员 许砚 / 3 系统管理员 沈听澜
-- ============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- 一、幂等清理（只清本脚本负责的范围，保留既有演示数据）
-- ----------------------------------------------------------------------------
DELETE FROM comment WHERE author_id IN (1, 4, 5, 7);
DELETE FROM follow WHERE user_id IN (1, 4, 5);
DELETE FROM patrol_record;
DELETE FROM tnr_node;
DELETE FROM project_settlement_note;
DELETE FROM sys_appeal;
DELETE FROM animal_change_log;
DELETE FROM animal_alias;

-- 复位档案合并演示
UPDATE animal SET merged_into_id = NULL, merged_at = NULL WHERE id = 11;

-- 复位上报回填字段（41 及以后为本脚本回填 / 新建范围）
UPDATE report
SET confirmed_at = NULL, confirm_due_at = NULL, auto_confirmed = 0,
    invalid = 0, invalid_reason = NULL, species_id = NULL
WHERE id >= 41;
DELETE FROM report WHERE id >= 61;

-- 复位异常捐赠原因（状态本身不变）
UPDATE donation SET abnormal_reason = NULL WHERE status = 'ABNORMAL';

-- 复位志愿签到
UPDATE task_signup SET checkin_at = NULL, checkin_photo = NULL, hours = NULL, absent = 0
WHERE user_id = 5;
UPDATE volunteer SET total_hours = 18.0 WHERE user_id = 5;

-- 复位本脚本补充的身份申请（既有 GRANTED 授权不动）
DELETE FROM sys_user_role
WHERE status IN ('PENDING', 'REJECTED')
  AND user_id IN (1, 4, 7) AND role_code IN ('VOLUNTEER', 'ADOPTER');

-- 复位本脚本补充的业务审计日志（既有登录 / 超时 / 定时任务日志保留）
DELETE FROM sys_log
WHERE action IN ('ROLE_APPLY', 'ROLE_REJECT', 'APPEAL', 'ANIMAL_MERGE',
                 'DONATION_FLAG', 'EXPENSE_APPROVE', 'REPORT_CLOSE');

-- 复位本脚本为账号 7 补充的消息（既有收件人 1/2/4/5 的消息保留）
DELETE FROM message WHERE receiver_id = 7;

-- ----------------------------------------------------------------------------
-- 二、留言（comment）：bizType = ANIMAL / PROJECT，bizId 为档案 / 项目 id 字符串
-- ----------------------------------------------------------------------------
INSERT INTO comment
  (biz_type, biz_id, author_id, content, status, reply_content, reply_visible,
   created_at, updated_at, created_by)
VALUES
  -- 动物档案 · 年糕(id=1)
  ('ANIMAL', '1', 4, '年糕最近毛色亮了很多，每天下午都在东门草坪晒太阳。', 'VISIBLE',
   '管理员回复：感谢持续观察，已记录它近期的活动情况。', 1,
   '2026-11-12 10:12:00', '2026-11-12 10:12:00', 4),
  ('ANIMAL', '1', 5, '今天投喂时它主动凑过来蹭腿，性格很亲人。', 'VISIBLE',
   NULL, 0, '2026-11-13 16:40:00', '2026-11-13 16:40:00', 5),
  ('ANIMAL', '1', 1, '希望年糕一直健健康康的，有空会再来记录它的近况。', 'PENDING_AUDIT',
   NULL, 0, '2026-11-14 09:05:00', '2026-11-14 09:05:00', 1),
  -- 动物档案 · 煤球(id=2)
  ('ANIMAL', '2', 1, '煤球右前爪旧伤恢复得怎么样了？', 'VISIBLE',
   '已复诊，走路基本正常，继续观察。', 1,
   '2026-11-10 14:22:00', '2026-11-10 14:22:00', 1),
  ('ANIMAL', '2', 7, '晚上在宿舍区垃圾桶旁见过它，警惕性比较高。', 'VISIBLE',
   NULL, 0, '2026-11-11 20:03:00', '2026-11-11 20:03:00', 7),
  -- 动物档案 · 小满(id=3)
  ('ANIMAL', '3', 4, '小满在图书馆北侧树上活动，拍到了很可爱的照片。', 'VISIBLE',
   NULL, 0, '2026-11-12 11:30:00', '2026-11-12 11:30:00', 4),
  ('ANIMAL', '3', 5, '三花短毛，右眼泪痕比之前轻了。', 'VISIBLE',
   NULL, 0, '2026-11-15 08:48:00', '2026-11-15 08:48:00', 5),
  -- 动物档案 · 初一(id=5)
  ('ANIMAL', '5', 1, '初一这周食量不错，体重稳定。', 'VISIBLE',
   NULL, 0, '2026-11-13 12:15:00', '2026-11-13 12:15:00', 1),
  ('ANIMAL', '5', 4, '建议继续记录它的体重变化。', 'VISIBLE',
   NULL, 0, '2026-11-16 17:26:00', '2026-11-16 17:26:00', 4),
  -- 动物档案 · 芝麻(id=8)
  ('ANIMAL', '8', 5, '芝麻喜欢躲在灌木丛里，不太容易靠近。', 'VISIBLE',
   NULL, 0, '2026-11-09 15:40:00', '2026-11-09 15:40:00', 5),
  -- 动物档案 · 栗子(id=12)
  ('ANIMAL', '12', 7, '栗子在投喂点附近活动，已绝育标记清晰。', 'VISIBLE',
   NULL, 0, '2026-11-17 10:08:00', '2026-11-17 10:08:00', 7),
  -- 募捐项目 · 东门草坪绝育(id=1)
  ('PROJECT', '1', 1, '支持东门草坪的绝育计划，希望明年能看到更多小猫健康放归。', 'VISIBLE',
   '感谢支持，项目进展会定期在公示页更新。', 1,
   '2026-11-08 13:20:00', '2026-11-08 13:20:00', 1),
  ('PROJECT', '1', 4, '捐款凭证已上传，麻烦管理员核对入账。', 'VISIBLE',
   NULL, 0, '2026-11-09 19:11:00', '2026-11-09 19:11:00', 4),
  -- 募捐项目 · 候鸟栖息地(id=2)
  ('PROJECT', '2', 5, '中心湖的候鸟最近多了起来，栖息地维护很有必要。', 'VISIBLE',
   NULL, 0, '2026-11-10 07:55:00', '2026-11-10 07:55:00', 5),
  ('PROJECT', '2', 7, '周末去观察站看到了白头鹎，活动记录已同步。', 'VISIBLE',
   NULL, 0, '2026-11-12 18:33:00', '2026-11-12 18:33:00', 7),
  -- 募捐项目 · 流浪犬医疗(id=3)
  ('PROJECT', '3', 1, '流浪犬医疗救助项目辛苦了，希望每只受伤的狗狗都能被及时发现。', 'VISIBLE',
   NULL, 0, '2026-11-11 21:04:00', '2026-11-11 21:04:00', 1),
  -- 募捐项目 · 外伤猫手术基金(id=5)
  ('PROJECT', '5', 4, '外伤猫手术基金用途透明，会持续关注支出公示。', 'VISIBLE',
   NULL, 0, '2026-11-14 15:18:00', '2026-11-14 15:18:00', 4);

-- ----------------------------------------------------------------------------
-- 三、关注（follow）：唯一键 (user_id, biz_type, biz_id)
-- ----------------------------------------------------------------------------
INSERT INTO follow (user_id, biz_type, biz_id, created_at, updated_at, created_by)
VALUES
  (1, 'ANIMAL', '1',  '2026-11-08 09:10:00', '2026-11-08 09:10:00', 1),
  (1, 'ANIMAL', '2',  '2026-11-08 09:10:00', '2026-11-08 09:10:00', 1),
  (1, 'ANIMAL', '3',  '2026-11-09 14:02:00', '2026-11-09 14:02:00', 1),
  (1, 'ANIMAL', '5',  '2026-11-10 18:44:00', '2026-11-10 18:44:00', 1),
  (1, 'PROJECT', '1', '2026-11-08 09:12:00', '2026-11-08 09:12:00', 1),
  (1, 'PROJECT', '2', '2026-11-11 10:30:00', '2026-11-11 10:30:00', 1),
  (4, 'ANIMAL', '1',  '2026-11-09 16:20:00', '2026-11-09 16:20:00', 4),
  (4, 'ANIMAL', '8',  '2026-11-12 13:55:00', '2026-11-12 13:55:00', 4),
  (4, 'ANIMAL', '12', '2026-11-15 08:18:00', '2026-11-15 08:18:00', 4),
  (4, 'PROJECT', '1', '2026-11-09 16:21:00', '2026-11-09 16:21:00', 4),
  (4, 'PROJECT', '5', '2026-11-14 15:20:00', '2026-11-14 15:20:00', 4),
  (5, 'ANIMAL', '2',  '2026-11-10 11:05:00', '2026-11-10 11:05:00', 5),
  (5, 'ANIMAL', '3',  '2026-11-13 09:40:00', '2026-11-13 09:40:00', 5),
  (5, 'ANIMAL', '20', '2026-11-16 19:12:00', '2026-11-16 19:12:00', 5),
  (5, 'PROJECT', '2', '2026-11-10 11:06:00', '2026-11-10 11:06:00', 5);

-- ----------------------------------------------------------------------------
-- 四、巡查记录（patrol_record）：前 6 条已转目击，后 6 条待归属
-- ----------------------------------------------------------------------------
INSERT INTO patrol_record
  (point_id, patrol_at, count_estimate, has_anomaly, anomaly_note, file_ids,
   recorder_id, converted_sighting_id, created_at, updated_at, created_by)
VALUES
  (1,  '2026-11-10 09:05:00', 3, 0, NULL, '[]', 2, 1, '2026-11-10 09:05:00', '2026-11-10 09:05:00', 2),
  (2,  '2026-11-11 09:20:00', 2, 0, NULL, '[]', 14, 2, '2026-11-11 09:20:00', '2026-11-11 09:20:00', 14),
  (3,  '2026-11-12 08:50:00', NULL, 1, '草丛里发现遗留的投喂塑料袋，已清理。', '[]', 2, NULL, '2026-11-12 08:50:00', '2026-11-12 08:50:00', 2),
  (4,  '2026-11-12 15:30:00', 4, 0, NULL, '[]', 14, 3, '2026-11-12 15:30:00', '2026-11-12 15:30:00', 14),
  (5,  '2026-11-13 10:10:00', 1, 0, NULL, '[]', 2, 4, '2026-11-13 10:10:00', '2026-11-13 10:10:00', 2),
  (6,  '2026-11-14 09:40:00', 5, 0, NULL, '[]', 14, 5, '2026-11-14 09:40:00', '2026-11-14 09:40:00', 14),
  (7,  '2026-11-15 16:00:00', NULL, 1, '围栏边有新的脚印，疑似流浪犬活动，需持续观察。', '[]', 2, NULL, '2026-11-15 16:00:00', '2026-11-15 16:00:00', 2),
  (8,  '2026-11-16 09:15:00', 2, 0, NULL, '[]', 14, 6, '2026-11-16 09:15:00', '2026-11-16 09:15:00', 14),
  (9,  '2026-11-17 10:45:00', 3, 0, NULL, '[]', 2, NULL, '2026-11-17 10:45:00', '2026-11-17 10:45:00', 2),
  (10, '2026-11-18 08:30:00', NULL, 0, NULL, '[]', 14, NULL, '2026-11-18 08:30:00', '2026-11-18 08:30:00', 14),
  (11, '2026-11-19 14:20:00', 2, 1, '猫屋保温垫破损，已登记待更换。', '[]', 2, NULL, '2026-11-19 14:20:00', '2026-11-19 14:20:00', 2),
  (12, '2026-11-20 09:55:00', 4, 0, NULL, '[]', 14, NULL, '2026-11-20 09:55:00', '2026-11-20 09:55:00', 14);

-- ----------------------------------------------------------------------------
-- 五、TNR 节点流水（tnr_node）：按任务当前阶段补齐前置节点
-- 阶段顺序 CATCH(0) → TRANSPORT(1) → SURGERY(2) → OBSERVE(3) → RELEASE(4)
-- 时间自洽：以 CATCH 为起点按阶段递增；任务头 occurred_at 视为当前节点时间，
-- 反推 CATCH 起点 = 当前节点时间 − 当前阶段序号天，再逐阶段 +1 天。
-- ----------------------------------------------------------------------------
-- 5.1 所有任务首节点 CATCH
INSERT INTO tnr_node (tnr_no, stage, handler_id, occurred_at, file_ids, note, created_at, updated_at, created_by)
SELECT t.tnr_no, 'CATCH', 2,
       DATE_SUB(t.occurred_at, INTERVAL
         CASE t.stage WHEN 'TRANSPORT' THEN 1 WHEN 'SURGERY' THEN 2
                      WHEN 'OBSERVE' THEN 3 WHEN 'RELEASE' THEN 4 ELSE 0 END DAY),
       '[]', '已在投喂点完成抓捕，状态稳定。', NOW(), NOW(), 2
FROM tnr_task t;

-- 5.2 已进入 TRANSPORT 及以后的任务，补转运节点
INSERT INTO tnr_node (tnr_no, stage, handler_id, occurred_at, file_ids, note, created_at, updated_at, created_by)
SELECT t.tnr_no, 'TRANSPORT', 2,
       DATE_ADD(DATE_SUB(t.occurred_at, INTERVAL
         CASE t.stage WHEN 'TRANSPORT' THEN 1 WHEN 'SURGERY' THEN 2
                      WHEN 'OBSERVE' THEN 3 WHEN 'RELEASE' THEN 4 ELSE 0 END DAY),
         INTERVAL 1 DAY),
       '[]', '已转运至合作医院 / 猫屋，途中无明显应激。', NOW(), NOW(), 2
FROM tnr_task t
WHERE t.stage IN ('TRANSPORT', 'SURGERY', 'OBSERVE', 'RELEASE');

-- 5.3 已进入 SURGERY 及以后的任务，补手术节点
INSERT INTO tnr_node (tnr_no, stage, handler_id, occurred_at, file_ids, note, created_at, updated_at, created_by)
SELECT t.tnr_no, 'SURGERY', 2,
       DATE_ADD(DATE_SUB(t.occurred_at, INTERVAL
         CASE t.stage WHEN 'TRANSPORT' THEN 1 WHEN 'SURGERY' THEN 2
                      WHEN 'OBSERVE' THEN 3 WHEN 'RELEASE' THEN 4 ELSE 0 END DAY),
         INTERVAL 2 DAY),
       '[]', '完成绝育手术，术中情况平稳。', NOW(), NOW(), 2
FROM tnr_task t
WHERE t.stage IN ('SURGERY', 'OBSERVE', 'RELEASE');

-- 5.4 已进入 OBSERVE 及以后的任务，补术后观察节点
INSERT INTO tnr_node (tnr_no, stage, handler_id, occurred_at, file_ids, note, created_at, updated_at, created_by)
SELECT t.tnr_no, 'OBSERVE', 2,
       DATE_ADD(DATE_SUB(t.occurred_at, INTERVAL
         CASE t.stage WHEN 'TRANSPORT' THEN 1 WHEN 'SURGERY' THEN 2
                      WHEN 'OBSERVE' THEN 3 WHEN 'RELEASE' THEN 4 ELSE 0 END DAY),
         INTERVAL 3 DAY),
       '[]', '术后观察期，进食与活动恢复正常。', NOW(), NOW(), 2
FROM tnr_task t
WHERE t.stage IN ('OBSERVE', 'RELEASE');

-- 5.5 已 RELEASE 的任务，补放归节点
INSERT INTO tnr_node (tnr_no, stage, handler_id, occurred_at, file_ids, note, created_at, updated_at, created_by)
SELECT t.tnr_no, 'RELEASE', 2, t.occurred_at, '[]',
       '恢复良好，已放归原活动区域。', NOW(), NOW(), 2
FROM tnr_task t
WHERE t.stage = 'RELEASE';

-- ----------------------------------------------------------------------------
-- 六、结项公示追加说明（project_settlement_note，挂 settlement id=1）
-- ----------------------------------------------------------------------------
INSERT INTO project_settlement_note (settlement_id, note, operator_id, created_at, updated_at, created_by)
VALUES
  (1, '补充说明：结余资金已按公示口径转入校园救助基金，后续使用将在捐赠明细中持续更新。',
   2, '2026-11-02 10:20:00', '2026-11-02 10:20:00', 2),
  (1, '术后回访记录已归档，相关票据由两名管理员复核后留存备查。',
   2, '2026-11-03 15:40:00', '2026-11-03 15:40:00', 2);

-- ----------------------------------------------------------------------------
-- 七、账号申诉（sys_appeal）：PENDING / ACCEPTED / REJECTED 三种状态各一
-- ----------------------------------------------------------------------------
INSERT INTO sys_appeal (user_no, reason, contact, status, ip, handled_by, handled_at, handle_note, created_at, updated_at)
VALUES
  ('2023010105', '账号被禁用后无法登录，本人未发布违规内容，恳请管理员核实恢复。',
   '13800000005', 'PENDING', '127.0.0.1', NULL, NULL, NULL,
   '2026-11-20 21:10:00', '2026-11-20 21:10:00'),
  ('2023019001', '此前因密码连续错误被锁定，现已确认是本人操作，申请解除限制。',
   '13800000001', 'ACCEPTED', '127.0.0.1', 3, '2026-11-12 09:30:00',
   '核实为本人操作，已恢复账号正常状态。',
   '2026-11-11 18:05:00', '2026-11-12 09:30:00'),
  ('2023010105', '申诉人称不了解平台规则，申请恢复账号。',
   '13800000005', 'REJECTED', '127.0.0.1', 3, '2026-11-08 14:00:00',
   '多次核实存在违规留言记录，维持禁用处理。',
   '2026-11-06 20:40:00', '2026-11-08 14:00:00');

-- ----------------------------------------------------------------------------
-- 八、档案合并演示：主档 id=10（可乐），副档 id=11（雪球）
-- 副档打 merged_into_id，副编号写入 animal_alias，并各记一条变更日志
-- ----------------------------------------------------------------------------
UPDATE animal
SET merged_into_id = 10, merged_at = '2026-11-05 10:00:00', updated_at = '2026-11-05 10:00:00'
WHERE id = 11;

INSERT INTO animal_alias (alias_code, animal_id, source_animal_id, created_at, updated_at, created_by)
VALUES ('CAT-2026-011', 10, 11, '2026-11-05 10:00:00', '2026-11-05 10:00:00', 2);

-- 8.1 合并变更日志
INSERT INTO animal_change_log (animal_id, field, before_value, after_value, reason, operator_id, created_at, updated_at, created_by)
VALUES
  (11, 'mergedInto', NULL, 'CAT-2026-010',
   '两条档案记录为同一动物，复核后合并至主档案 CAT-2026-010。', 2,
   '2026-11-05 10:00:00', '2026-11-05 10:00:00', 2),
  (10, 'mergedFrom', NULL, 'CAT-2026-011',
   '两条档案记录为同一动物，复核后合并至主档案 CAT-2026-010。', 2,
   '2026-11-05 10:00:00', '2026-11-05 10:00:00', 2);

-- 8.2 常规字段变更历史（features / internalNote）
INSERT INTO animal_change_log (animal_id, field, before_value, after_value, reason, operator_id, created_at, updated_at, created_by)
VALUES
  (1,  'features', NULL, '左耳有缺口，亲人，常在投喂点附近活动；近期体重稳定。',
   '管理员复核档案特征描述后更新。', 2, '2026-11-06 11:20:00', '2026-11-06 11:20:00', 2),
  (2,  'features', NULL, '右前爪有旧伤，复诊后走路基本正常，怕人。',
   '复诊后补充伤情恢复情况。', 2, '2026-11-07 15:00:00', '2026-11-07 15:00:00', 2),
  (3,  'internalNote', NULL, '投喂点观察：近两周精神状态稳定，建议继续记录体重。',
   '管理员补记内部观察备注。', 14, '2026-11-08 09:40:00', '2026-11-08 09:40:00', 14),
  (5,  'features', NULL, '橘白相间，体型偏胖，喜欢趴在食堂后门。',
   '管理员复核外观特征后更新。', 2, '2026-11-09 13:15:00', '2026-11-09 13:15:00', 2),
  (8,  'internalNote', NULL, '曾有学生投诉夜间叫声，已调整投喂时间。',
   '根据反馈补充内部备注。', 14, '2026-11-10 17:25:00', '2026-11-10 17:25:00', 14),
  (12, 'features', NULL, '黑白花色，鼻头有黑点，喜欢追人。',
   '管理员复核外观特征后更新。', 2, '2026-11-12 10:50:00', '2026-11-12 10:50:00', 2),
  (20, 'features', NULL, '胆小，夜间活动，常在宿舍区垃圾桶附近。',
   '结合目击记录补充活动习性。', 14, '2026-11-14 16:30:00', '2026-11-14 16:30:00', 14),
  (30, 'internalNote', NULL, '投喂点观察：未见明显外伤，继续跟踪毛色与体重。',
   '管理员补记内部观察备注。', 2, '2026-11-16 11:05:00', '2026-11-16 11:05:00', 2);

-- ----------------------------------------------------------------------------
-- 九、上报结案确认 / 无效标记 / 物种上报
-- 9.1 上报人手动确认结案（confirmed_at 有值，非自动确认）
-- ----------------------------------------------------------------------------
UPDATE report
SET confirmed_at = DATE_ADD(created_at, INTERVAL 1 DAY),
    confirm_due_at = NULL, auto_confirmed = 0, invalid = 0, invalid_reason = NULL,
    updated_at = DATE_ADD(created_at, INTERVAL 1 DAY)
WHERE id IN (41, 42, 44, 45, 46, 48, 49, 50, 52, 53, 56, 57, 58);

-- 9.2 定时任务自动确认结案（auto_confirmed=1）
UPDATE report
SET confirmed_at = DATE_ADD(created_at, INTERVAL 8 DAY),
    confirm_due_at = NULL, auto_confirmed = 1, invalid = 0, invalid_reason = NULL,
    updated_at = DATE_ADD(created_at, INTERVAL 8 DAY)
WHERE id IN (43, 47, 51, 55);

-- 9.3 无效上报（不进入确认流程，记录无效原因）
UPDATE report
SET invalid = 1, invalid_reason = close_reason,
    confirmed_at = created_at, confirm_due_at = NULL, auto_confirmed = 0,
    updated_at = created_at
WHERE id IN (54, 59);

-- 9.4 仍在确认期内（待上报人确认）；截止时间推到演示日之后，避免出现逾期未确认的矛盾状态
UPDATE report
SET confirmed_at = NULL,
    confirm_due_at = '2026-12-05 19:15:22',
    auto_confirmed = 0, invalid = 0, invalid_reason = NULL
WHERE id = 60;

-- 9.5 大型野生动物物种上报（野猪 species_id=6，无关联档案）
INSERT INTO report
  (id, report_no, type, point_id, description, file_ids, reporter_id, animal_id, species_id,
   status, close_reason, contact, created_at, updated_at, created_by)
VALUES
  (61, 'RP20261121061', 'DISTURB', 7,
   '老校区围墙边发现野猪出没，翻动垃圾桶，学生较为担心，请管理员核实处置。',
   '[]', 7, NULL, 6, 'PENDING', NULL, '13800000007',
   '2026-11-20 18:20:00', '2026-11-20 18:20:00', 7),
  (62, 'RP20261121062', 'NEW_ARRIVAL', 12,
   '北门绿化带目击一只大型野生动物，疑似野猪，未靠近人群，请记录并观察。',
   '[]', 1, NULL, 6, 'PENDING', NULL, '13800000001',
   '2026-11-21 07:40:00', '2026-11-21 07:40:00', 1);

-- ----------------------------------------------------------------------------
-- 十、异常捐赠原因（50 笔 ABNORMAL，按编号分组给出口径化原因）
-- ----------------------------------------------------------------------------
UPDATE donation
SET abnormal_reason = CASE MOD(id, 4)
    WHEN 0 THEN '凭证截图模糊，无法辨认付款金额与流水号，待捐赠人补充。'
    WHEN 1 THEN '收款账号与登记信息不一致，需要人工核对实名后再入账。'
    WHEN 2 THEN '捐赠金额与到账记录不符，暂挂异常待复核。'
    ELSE '未上传有效支付凭证，超过待核对期限自动标记为异常。'
  END
WHERE status = 'ABNORMAL';

-- ----------------------------------------------------------------------------
-- 十一、志愿签到：苏晚(id=5) 已完成任务 1、2 签到，工时按任务时长 2.0 累加
-- ----------------------------------------------------------------------------
UPDATE task_signup
SET checkin_at = '2026-11-23 09:10:00', hours = 2.0, absent = 0, updated_at = '2026-11-23 09:10:00'
WHERE task_id = 1 AND user_id = 5;
UPDATE task_signup
SET checkin_at = '2026-11-24 09:12:00', hours = 2.0, absent = 0, updated_at = '2026-11-24 09:12:00'
WHERE task_id = 2 AND user_id = 5;
UPDATE volunteer SET total_hours = 22.0, updated_at = NOW() WHERE user_id = 5;

-- ----------------------------------------------------------------------------
-- 十二、身份申请（复用 sys_user_role：PENDING 待审 / GRANTED 已授权 / REJECTED 已驳回）
-- 可申请身份仅 VOLUNTEER、ADOPTER；既有 GRANTED 授权保留不动。
-- ----------------------------------------------------------------------------
INSERT INTO sys_user_role
  (user_id, role_code, granted_by, granted_at, expire_at, created_at, updated_at,
   created_by, status, apply_reason, available_slots)
VALUES
  -- 待审：青檐一号(id=1) 申请志愿者
  (1, 'VOLUNTEER', NULL, NULL, NULL, '2026-11-26 10:15:00', '2026-11-26 10:15:00', 1,
   'PENDING', '参与校园巡查与投喂点维护，周末时间充裕，愿意长期跟进。', '周六上午 / 周日下午'),
  -- 待审：青檐一号(2023019001, id=7) 申请认养人
  (7, 'ADOPTER', NULL, NULL, NULL, '2026-11-27 19:40:00', '2026-11-27 19:40:00', 7,
   'PENDING', '有稳定住宿与养猫经验，申请认养一只亲人的流浪猫，承诺科学喂养。', NULL),
  -- 历史驳回：陈芋(id=4) 申请志愿者
  (4, 'VOLUNTEER', NULL, NULL, NULL, '2026-11-05 14:20:00', '2026-11-06 09:30:00', 4,
   'REJECTED', '希望加入志愿投喂队伍，时间上可以配合排班。 ｜ 审批意见：本学期排班时段与你登记的空闲时间冲突，暂不通过，下学期可再申请。', '周三下午'),
  -- 历史驳回：青檐一号(id=1) 申请认养人
  (1, 'ADOPTER', NULL, NULL, NULL, '2026-11-06 20:05:00', '2026-11-07 11:00:00', 1,
   'REJECTED', '宿舍住宿条件有限，担心无法长期照料，先了解认养流程。 ｜ 审批意见：当前住宿条件暂不满足认养要求，待条件成熟后可再次提交。', NULL);

-- ----------------------------------------------------------------------------
-- 十三、业务审计日志（sys_log）：覆盖身份申请 / 审批 / 申诉 / 档案合并 /
-- 捐赠标记 / 支出复核 / 上报结案等治理动作，便于后台操作日志页走查。
-- actor_id=0 表示系统 / 匿名访客，与后端 AuditLog.successAs(0L, ...) 口径一致。
-- ----------------------------------------------------------------------------
INSERT INTO sys_log
  (actor_id, actor_role, action, biz_type, biz_id, before_json, after_json, ip,
   result, fail_code, request_id, created_at, updated_at, created_by)
VALUES
  (1,  'STUDENT',       'ROLE_APPLY',    'sys_user_role', '17',          NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-26 10:15:00', '2026-11-26 10:15:00', 1),
  (7,  'STUDENT',       'ROLE_APPLY',    'sys_user_role', '18',          NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-27 19:40:00', '2026-11-27 19:40:00', 7),
  (3,  'SYSTEM_ADMIN',  'ROLE_REJECT',   'sys_user_role', '19',          NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-06 09:30:00', '2026-11-06 09:30:00', 3),
  (3,  'SYSTEM_ADMIN',  'ROLE_REJECT',   'sys_user_role', '20',          NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-07 11:00:00', '2026-11-07 11:00:00', 3),
  (0,  'GUEST',         'APPEAL',       'sys_appeal',    '2023010105',  NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-20 21:10:00', '2026-11-20 21:10:00', NULL),
  (3,  'SYSTEM_ADMIN',  'APPEAL',       'sys_appeal',    '2023019001',  NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-12 09:30:00', '2026-11-12 09:30:00', 3),
  (2,  'ANIMAL_ADMIN',  'ANIMAL_MERGE', 'ANIMAL',        'CAT-2026-010', NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-05 10:00:00', '2026-11-05 10:00:00', 2),
  (2,  'ANIMAL_ADMIN',  'DONATION_FLAG','DONATION',      'DN202611210116', NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-15 13:20:00', '2026-11-15 13:20:00', 2),
  (14, 'ANIMAL_ADMIN',  'EXPENSE_APPROVE','EXPENSE',      'EX202611210001', NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-10 16:00:00', '2026-11-10 16:00:00', 14),
  (2,  'ANIMAL_ADMIN',  'REPORT_CLOSE', 'REPORT',        'RP20261121043', NULL, NULL, '127.0.0.1', 'SUCCESS', NULL, NULL, '2026-11-12 10:00:00', '2026-11-12 10:00:00', 2);

-- ----------------------------------------------------------------------------
-- 十四、消息中心：为账号 7（2023019001）补齐四类通知，覆盖未读 / 已读状态
-- ----------------------------------------------------------------------------
INSERT INTO message
  (receiver_id, type, title, biz_type, biz_id, read_flag, read_at, created_at, updated_at, created_by)
VALUES
  (7, 'DONATION_PROGRESS', '募捐项目进度更新', 'PROJECT', 'PRJ-2026-001', 0, NULL,
   '2026-11-19 12:00:00', '2026-11-19 12:00:00', 2),
  (7, 'ORDER_PROGRESS', '你上报的救助工单有新进展', 'RESCUE_ORDER', 'RO20261121001', 0, NULL,
   '2026-11-20 09:30:00', '2026-11-20 09:30:00', 2),
  (7, 'ORDER_PROGRESS', '你上报的救助工单有新进展', 'RESCUE_ORDER', 'RO20261121005', 1, '2026-11-18 15:20:00',
   '2026-11-17 18:00:00', '2026-11-18 15:20:00', 2),
  (7, 'HEALTH_REMINDER', '你关注的团子有新的健康记录', 'ANIMAL', 'CAT-2026-104', 1, '2026-11-16 10:05:00',
   '2026-11-15 08:40:00', '2026-11-16 10:05:00', 2);

-- 演示环境保留当前验收学号；首次注册前由系统管理员在“后台管理 → 学籍名单”维护。
INSERT INTO base_roster (user_no, name, dept, grade, imported_batch)
SELECT '242210709228', 'leyon', '计算机学院', '2024', '2026级新生'
WHERE NOT EXISTS (SELECT 1 FROM base_roster WHERE user_no = '242210709228');

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 核对
-- ----------------------------------------------------------------------------
SELECT 'comments'        AS item, COUNT(*) FROM comment
UNION ALL SELECT 'follows',         COUNT(*) FROM follow
UNION ALL SELECT 'patrols',          COUNT(*) FROM patrol_record
UNION ALL SELECT 'tnr_nodes',      COUNT(*) FROM tnr_node
UNION ALL SELECT 'settlement_notes',COUNT(*) FROM project_settlement_note
UNION ALL SELECT 'appeals',         COUNT(*) FROM sys_appeal
UNION ALL SELECT 'change_logs',     COUNT(*) FROM animal_change_log
UNION ALL SELECT 'aliases',         COUNT(*) FROM animal_alias
UNION ALL SELECT 'reports_confirmed', COUNT(*) FROM report WHERE confirmed_at IS NOT NULL
UNION ALL SELECT 'reports_invalid',  COUNT(*) FROM report WHERE invalid = 1
UNION ALL SELECT 'reports_species',  COUNT(*) FROM report WHERE species_id IS NOT NULL
UNION ALL SELECT 'donations_abnormal_with_reason', COUNT(*) FROM donation WHERE status='ABNORMAL' AND abnormal_reason IS NOT NULL
UNION ALL SELECT 'signups_checkedin', COUNT(*) FROM task_signup WHERE checkin_at IS NOT NULL
UNION ALL SELECT 'applications_pending', COUNT(*) FROM sys_user_role WHERE status='PENDING'
UNION ALL SELECT 'applications_rejected', COUNT(*) FROM sys_user_role WHERE status='REJECTED'
UNION ALL SELECT 'business_logs', COUNT(*) FROM sys_log WHERE action IN ('ROLE_APPLY','ROLE_REJECT','APPEAL','ANIMAL_MERGE','DONATION_FLAG','EXPENSE_APPROVE','REPORT_CLOSE')
UNION ALL SELECT 'messages_for_user7', COUNT(*) FROM message WHERE receiver_id = 7;

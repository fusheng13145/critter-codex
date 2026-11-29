-- ============================================================
-- V32 志愿任务菜单对注册学生常驻
--
-- 口径与认养专区对齐：
--   * STUDENT 可以看到"志愿任务"菜单并浏览任务广场；
--   * 报名、打卡、我的任务、排班仍要求 VOLUNTEER 叠加身份；
--   * 未持志愿者身份时，页面展示"申请志愿者身份"入口，而不是隐藏菜单。
-- 因此这里只补 menu:volunteer，不补 task:join。
-- ============================================================
SET NAMES utf8mb4;

INSERT INTO sys_role_permission (role_code, perm_code)
VALUES ('STUDENT', 'menu:volunteer')
ON DUPLICATE KEY UPDATE perm_code = VALUES(perm_code);

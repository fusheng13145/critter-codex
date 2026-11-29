-- ============================================================
-- V30 校园公告独立成菜单
--
-- 背景：
--   公告（FR-N-01，/notices）此前与消息中心（FR-N-02，/messages）共用
--   menu:content，前端只能把"校园公告"做成消息中心页头里的一个按钮。
--   两者的数据源、受众与生命周期都不一样：公告面向全校公开、发布后
--   长期可查；消息是发给具体账号的站内提醒、可标记已读。共用菜单码会
--   让侧栏与信息架构把两者当成一件事。
--
-- 口径：
--   * 新增 menu:notice，路径 /notices；侧栏位于"志愿任务"与"消息中心"之间；
--   * 公告是公开内容，五类角色都可见；系统管理员只多这一项公开内容菜单，
--     V24 收敛掉的业务菜单（archive／fund／content）不恢复；
--   * menu:content 只留给消息中心，语义收敛为"个人站内消息"。
-- ============================================================
SET NAMES utf8mb4;

INSERT IGNORE INTO sys_permission (perm_code, perm_name, type, path) VALUES
('menu:notice', '校园公告', 'MENU', '/notices');

INSERT IGNORE INTO sys_role_permission (role_code, perm_code) VALUES
('STUDENT', 'menu:notice'),
('ADOPTER', 'menu:notice'),
('VOLUNTEER', 'menu:notice'),
('ANIMAL_ADMIN', 'menu:notice'),
('SYS_ADMIN', 'menu:notice'),
('SYSTEM_ADMIN', 'menu:notice');

-- ============================================================
-- V24 系统管理员职责边界收敛
--
-- 背景：
--   方案 A 双管理员分离——系统管理员是平台治理角色（账号、身份审批、
--   权限、字典、日志、大盘），动物管理员是业务责任人（档案、救助、
--   认养、资金、医疗、志愿）。早期种子把 archive／fund／content 三个
--   业务菜单也配给了系统管理员，与《功能分析说明书》§2 矩阵不符。
--
-- 口径：
--   * 系统管理员菜单只保留 home／stats／admin／me，去掉业务后台菜单；
--   * 接口权限点维持治理集合，不含业务写权与业务审核权；
--   * 业务数据只读审计由只读接口承担，不通过业务菜单进入；
--   * SYS_ADMIN（文档码）与 SYSTEM_ADMIN（历史种子码）成对重写。
-- ============================================================
SET NAMES utf8mb4;

DELETE FROM sys_role_permission
WHERE role_code IN ('SYS_ADMIN', 'SYSTEM_ADMIN');

INSERT INTO sys_role_permission (role_code, perm_code) VALUES
-- 菜单：工作台 / 数据统计 / 后台管理 / 个人中心
('SYS_ADMIN', 'menu:home'),
('SYS_ADMIN', 'menu:stats'),
('SYS_ADMIN', 'menu:admin'),
('SYS_ADMIN', 'menu:me'),
-- 接口：治理集合（只读公开档案与大盘，无业务写/审权）
('SYS_ADMIN', 'animal:read'),
('SYS_ADMIN', 'dict:read'),
('SYS_ADMIN', 'dict:write'),
('SYS_ADMIN', 'user:manage'),
('SYS_ADMIN', 'role:manage'),
('SYS_ADMIN', 'log:read'),
('SYS_ADMIN', 'stats:read'),
('SYS_ADMIN', 'file:upload'),

('SYSTEM_ADMIN', 'menu:home'),
('SYSTEM_ADMIN', 'menu:stats'),
('SYSTEM_ADMIN', 'menu:admin'),
('SYSTEM_ADMIN', 'menu:me'),
('SYSTEM_ADMIN', 'animal:read'),
('SYSTEM_ADMIN', 'dict:read'),
('SYSTEM_ADMIN', 'dict:write'),
('SYSTEM_ADMIN', 'user:manage'),
('SYSTEM_ADMIN', 'role:manage'),
('SYSTEM_ADMIN', 'log:read'),
('SYSTEM_ADMIN', 'stats:read'),
('SYSTEM_ADMIN', 'file:upload');

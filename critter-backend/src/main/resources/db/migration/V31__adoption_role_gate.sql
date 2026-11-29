-- ============================================================
-- V31 认养申请按身份收口
--
-- 背景：
--   普通注册学生（仅 STUDENT）此前也能提交云认养与离校领养申请，
--   而前端身份申请入口明确写明"ADOPTER 认养人（可提交云认养申请）"。
--   实际接口只校验登录、未校验叠加身份，形成越权入口。
--
-- 口径：
--   * POST /adoptions 与 POST /adoption-requests 仅 ADOPTER / VOLUNTEER 可调用；
--   * STUDENT 不再持有 adoption:apply，需先在个人中心申请身份并由系统管理员审批；
--   * ADOPTER / VOLUNTEER 保留申请权，叠加身份视为可信资格。
-- ============================================================
SET NAMES utf8mb4;

DELETE FROM sys_role_permission
WHERE role_code = 'STUDENT' AND perm_code = 'adoption:apply';

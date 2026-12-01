-- 陈芋、苏晚均为认养演示账号：确保 sys_user_role 里都有 ADOPTER，避免“有认养记录却没有认养人身份”
INSERT IGNORE INTO sys_user_role (user_id, role_code, status, granted_at, granted_by)
SELECT id, 'ADOPTER', 'GRANTED', NOW(), 1 FROM sys_user WHERE user_no IN ('2023010103', '2023010104');

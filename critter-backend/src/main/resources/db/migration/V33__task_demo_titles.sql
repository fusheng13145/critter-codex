-- ============================================================
-- V33 志愿任务演示数据补齐标题与说明
--
-- 背景：demo/qywl-demo.sql 的 task 种子漏写 title / description，
-- 任务卡与报名确认框都显示空标题。这里按任务类型补齐既有 8 条演示任务，
-- 同时修正种子脚本，后续演示重置不再出现空标题。
-- ============================================================
SET NAMES utf8mb4;

UPDATE task SET title = '校园流浪猫 TNR 协助',
       description = '协助诱捕、术后观察与放归记录，需提前 10 分钟到场。'
WHERE id = 1 AND (title IS NULL OR title = '');

UPDATE task SET title = '受伤流浪猫转运协助',
       description = '配合救助队把受伤动物转运至合作医院，需使用航空箱。'
WHERE id = 2 AND (title IS NULL OR title = '');

UPDATE task SET title = '猫舍清洁与消毒',
       description = '清理猫舍、更换垫料并对公共区域消毒，工具由点位提供。'
WHERE id = 3 AND (title IS NULL OR title = '');

UPDATE task SET title = '学生一食堂投喂',
       description = '按定点路线投喂并记录数量，避免与其他投喂点重复。'
WHERE id = 4 AND (title IS NULL OR title = '');

UPDATE task SET title = '南区宿舍 TNR 巡查',
       description = '巡查南区宿舍流浪猫活动点，记录新出现个体与健康状况。'
WHERE id = 5 AND (title IS NULL OR title = '');

UPDATE task SET title = '体育馆西侧转运',
       description = '协助转运待绝育个体，按约定时间在体育馆西侧集合。'
WHERE id = 6 AND (title IS NULL OR title = '');

UPDATE task SET title = '一号教学楼清洁',
       description = '清洁教学楼投喂点及周边地面，结束后拍照留档。'
WHERE id = 7 AND (title IS NULL OR title = '');

UPDATE task SET title = '东门草坪投喂',
       description = '东门草坪日常投喂与饮水点补充，注意收走一次性容器。'
WHERE id = 8 AND (title IS NULL OR title = '');

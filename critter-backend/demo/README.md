# 青檐万灵册演示数据集

本目录提供可重复生成的演示数据，用于答辩、UI 走查和联调。数据全部由
`scripts/demo/generate_demo_data.py` 以固定随机种子生成，金额单位为“分”，
与后端接口契约一致。

## 数据构成

| 数据 | 数量 | 说明 |
|---|---:|---|
| 动物档案 | 200 | 170 猫、20 犬、10 其他；覆盖在校园、治疗、住院、待放归、放归、失踪、死亡、已领养 |
| 动物群体 | 5 | 松鼠、黄鼬、刺猬、白头鹎、珠颈斑鸠；含目击记录 50 条 |
| 物种出现记录 | 30 | 覆盖 8 个物种、12 个校园点位 |
| 募捐项目 | 12 | 7 个 FUNDING、1 个 PENDING_SETTLE、1 个 SETTLED、1 个 ENDED、1 个 DRAFT、1 个 PENDING_AUDIT |
| 项目预算 | 36 | 每个项目 3 条预算，合计不超过目标金额 |
| 捐赠 | 1200 | 900 VERIFIED、250 PENDING_VERIFY、50 ABNORMAL |
| 支出 | 45 | 27 APPROVED、9 FIRST_APPROVED、5 PENDING_REVIEW、4 REJECTED |
| 上报 / 工单 | 60 / 60 | 覆盖 PENDING、PROCESSING、TO_REVISIT、CLOSED、TIMEOUT |
| 认养 | 20 | 12 ACTIVE、4 EXPIRED、2 PENDING_PAYMENT、1 CLOSED、1 REJECTED |
| 健康记录 | 160 | 体重、疫苗、驱虫、病史 |
| 结项公示 | 1 | `PRJ-2026-009` 已 SETTLED，可匿名查看公示 |
| 公告 / 消息 | 10 / 30 | 用于首页、公告与消息中心走查 |
| 志愿任务 / 报名 | 8 / 20 | 用于志愿页面走查 |

## 补充演示数据（seed-supplement.sql）

`scripts/demo/seed-supplement.sql` 在主数据集之上补齐后期迭代新增、但主生成器尚未覆盖的功能面；
脚本幂等（先清理本脚本写入范围再重插），可重复导入，不改动资金恒等式。一键重置脚本会在主数据后自动导入它。

| 数据 | 数量 | 说明 |
|---|---:|---|
| 留言 comment | 17 | 动物档案 / 募捐项目两类；16 条可见、1 条待审核，部分带管理员回复 |
| 关注 follow | 15 | 学生关注动物与项目，唯一键 (user, biz_type, biz_id) |
| 巡查记录 patrol_record | 12 | 覆盖正常 / 异常；6 条已转目击、6 条待归属 |
| TNR 节点 tnr_node | 60 | 按 20 个任务当前阶段补齐 CATCH→…→RELEASE 流水，时间逐级递增 |
| 结项追加说明 | 2 | 挂在已结项项目 PRJ-2026-009 公示下 |
| 账号申诉 sys_appeal | 3 | PENDING / ACCEPTED / REJECTED 各 1 条 |
| 档案变更日志 | 10 | 含 1 组合并日志 + 8 条字段变更历史 |
| 合并别名 animal_alias | 1 | 主档 CAT-2026-010 合并副档 CAT-2026-011 的演示 |
| 上报状态回填 | — | 已结案区分手动确认 / 自动确认 / 待确认；2 条无效上报；2 条野猪物种上报 |
| 异常捐赠原因 | 50 | ABNORMAL 捐赠分组给出口径化异常原因 |
| 志愿签到 | 2 | 志愿者已完成 2 次签到，工时按任务时长累加 |
| 身份申请 | 4 | 2 条待审（志愿者 / 认养人）+ 2 条历史驳回 |
| 业务审计日志 | 10 | 覆盖申请、审批、申诉、合并、捐赠标记、支出复核、结案等动作 |

资金恒等式：

```text
project.raised_amount = SUM(VERIFIED donation.amount)
project.spent_amount  = SUM(APPROVED expense.amount)
```

导入脚本会自动回填这两列，并在结束时检查 `fund_mismatch=0`。

## 一键重置

在 `critter-backend` 目录执行：

```powershell
# 联调库（默认）
.\scripts\demo\reset-demo.ps1 -Database critter_codex_dev -Force

# 主库（答辩演示）
.\scripts\demo\reset-demo.ps1 -Database critter_codex -Force
```

脚本会清空业务表，保留账号、角色、字典、点位、物种和医院；只应对演示库执行。
默认数据库账号 `root/1234`，端口 `127.0.0.1:3306`，可用参数覆盖。

只重新生成 SQL、不导入：

```powershell
python .\scripts\demo\generate_demo_data.py --output .\demo\qywl-demo.sql
```

## 演示账号

| 角色 | 学号 | 密码 | 用途 |
|---|---|---|---|
| 学生 | `2023010173` | `Qy@2026` | 上报、我的上报 |
| 动物管理员 A | `2023010101` | `Admin@2026` | 状态迁移、支出登记、结项 |
| 动物管理员 B | `2023010111` | `Admin@2026` | 大额支出第一签 |
| 动物管理员 C | `2023010112` | `Admin@2026` | 大额支出第二签 |
| 系统管理员 | `2023010102` | `Admin@2026` | 用户、字典、审计 |

> B/C 是为了演示 >500 元支出的双人复核而新增的演示账号，不改变既有账号。

## 已有数据库的 Flyway 历史修复

如果数据库是从早期分支升级过来的，可能残留已被 `V11` 取代的 `V2` 记录，
或残留旧分支的 `V14__expense_double_sign_stage`。Flyway `repair` 的语义是把
这些“本地已不存在的迁移”标记为 `DELETE`。本机演示库可执行：

```sql
UPDATE flyway_schema_history SET type = 'DELETE' WHERE version = '2';
-- 仅当历史里仍存在旧分支的 V14 expense 时：
UPDATE flyway_schema_history SET type = 'DELETE' WHERE version = '14';
```

全新数据库直接执行 `flyway migrate` 即可，不需要这段修复。

## 已知边界

- 动物封面为空，前端显示占位图；这是为了避免演示数据依赖外部图片资源。
- 捐赠中 1200 笔含 250 笔待核对、50 笔异常，资金汇总只统计 900 笔 VERIFIED。
- 项目 8/9 的已筹金额高于目标金额，用于展示“超额达标”与结项公示；项目 10 为到期未达标结束。
- 文件表（sys_file）不导入：演示数据不依赖外部图片资源，动物 / 项目封面留占位图。
- 操作日志除登录 / 登出 / 超时 / 定时任务外，补充脚本另预置少量业务治理动作，便于后台日志页走查；现场操作产生的新日志由后端实时写入。

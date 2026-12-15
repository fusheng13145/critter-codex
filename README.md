# 青檐万灵册 · 校园生物档案与救助平台

软件体系结构课程设计项目。面向校园流浪动物的档案管理与救助协作平台，覆盖生物档案、救助上报与工单流转、认养与领养回访、医疗与 TNR 全链路、志愿排班、资金公示与公告通知等模块；按学生 / 志愿者、认养人、动物管理员、系统管理员等身份做菜单与数据范围隔离。

## 一、技术栈

| 层 | 技术与版本 |
| --- | --- |
| 后端 | Spring Boot 3.5.16、Java 21、MyBatis-Plus 3.5.18.1、Flyway、MySQL 8、JWT + BCrypt、POI、ZXing、PDFBox |
| 前端 | Vue 3.5、TypeScript 6、Vite 8、Vue Router 5、Pinia 4、Element Plus 2.14、Axios 1.21 |
| 存储 | MySQL（业务 / 元数据 / 权限 / 审计）；Redis 可选，默认进程内 memory 缓存；附件落本地 `data/files` |
| 部署 | 本地进程部署（jar + 静态代理）；`deploy/` 另含 Docker Compose / Dockerfile 与备份恢复脚本 |

> 本项目不使用 MinIO、消息队列、在线支付或图谱数据库。

## 二、目录结构

```text
critter-codex/
├─ critter-backend/          # Spring Boot 后端
│  ├─ src/main/java/         # 42 个控制器、198 个方法级接口映射、602 个 Java 文件
│  ├─ src/main/resources/db/migration/   # Flyway 迁移脚本 V1–V37（36 份，V2 未使用）
│  ├─ scripts/               # 演示数据生成 / 重置脚本
│  └─ pom.xml
├─ critter-frontend/         # Vue 3 前端
│  ├─ src/                   # 87 个 Vue 文件（70 视图 + 15 组件 + 布局与根组件）
│  ├─ package.json
│  └─ vite.config.ts
├─ deploy/                   # 部署与备份恢复脚本（Compose、Dockerfile、Nginx、ps1）
├─ docs/                     # 需求 / 设计 / 接口 / 数据库 / 测试等设计文档与审计记录
├─ 交付材料/                  # 课程提交材料（Git 忽略，不进入源代码包）
└─ README.md
```

## 三、环境要求

| 组件 | 版本 / 说明 |
| --- | --- |
| JDK | 21（`C:\Program Files\Java\jdk-21`） |
| Maven | 3.9+（后端自带 `mvnw.cmd`） |
| MySQL | 8.0+，字符集 utf8mb4，库名 `critter_codex` |
| Node.js | 20.19+ 或 22.12+（Vite 8 要求；部署包静态托管仅需 Node 内置模块） |
| 端口 | 后端 8080，前端 5173；端口被占用可通过环境变量覆盖 |

## 四、从源码运行

### 1. 准备数据库

```powershell
mysql -uroot -p1234 -e "CREATE DATABASE IF NOT EXISTS critter_codex DEFAULT CHARACTER SET utf8mb4;"
```

后端启动时 Flyway 自动建表并校验迁移；如需直接还原演示数据，导入 `交付材料/06_数据库备份.sql`。

### 2. 启动后端

```powershell
cd critter-backend
./mvnw.cmd spring-boot:run
```

或打包后运行：

```powershell
./mvnw.cmd -DskipTests clean package
java -jar target/critter-backend-0.0.1-SNAPSHOT.jar --server.port=8080
```

### 3. 启动前端

```powershell
cd critter-frontend
npm install
npm run dev
```

浏览器访问 `http://127.0.0.1:5173`，Vite 将 `/api` 代理到后端 8080。

### 4. 构建与测试

```powershell
# 后端单元与控制器测试（H2，隔离 Web 层与业务规则）
cd critter-backend
./mvnw.cmd test

# 真实 MySQL 集成测试（使用 critter_codex_it，需本机 3306）
$env:CRITTER_MYSQL_IT="true"; $env:CRITTER_MYSQL_USER="root"; $env:CRITTER_MYSQL_PASSWORD="1234"
./mvnw.cmd test "-Dtest=*IT"

# 前端类型检查 + 构建
cd critter-frontend
npm run build
```

## 五、从部署包运行（离线演示）

无需编译源码：解压 `交付材料/05_部署包与说明.zip`，按包内 `部署说明.md`（或 `.docx`）执行——导入 `06_数据库备份.sql` → 启动后端 jar → 启动 `serve.mjs` 静态代理 → 浏览器验证。

## 六、演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 学生 / 志愿者 | 2023019001 | Qy@2026 |
| 动物管理员 | 2023010101 | Admin@2026 |
| 系统管理员 | 2023010102 | Admin@2026 |

## 七、交付材料清单

`交付材料/` 目录内（Git 忽略，不进入源代码包）：

| 编号 | 文件 | 说明 |
| --- | --- | --- |
| 01 | `01_预习报告.docx` | 需求、原型与数据库设计 |
| 02 | `02_项目报告.docx` | 需求—设计—实现—测试—总结 |
| 03 | `03_答辩PPT.pptx` | 33 页答辩幻灯，A / B / C 三段切片编排 |
| 04 | `04_源代码.zip` | 前后端源码与部署脚本（排除产物、依赖与交付目录） |
| 05 | `05_部署包与说明.zip` | 可执行 jar、前端 dist、启动脚本、代理与部署说明 |
| 06 | `06_数据库备份.sql` | 可还原的库表结构与演示数据 |
| 07 | `07_交付清单.md` | 逐项对照、验证记录与文件校验值 |
| 08 | `08_项目演示视频.mp4` | 真实系统操作录屏，含旁白与烧录字幕，2 分 41 秒 |

## 八、演示数据概览（当前库实测）

- 动物档案 200 只，已绝育 130 只；认养关系 22 条（生效 12 条）。
- 救助上报 63 条，工单 61 条；志愿班次 11 个、报名 12 条。
- 公告 10 条；募捐项目 12 个；捐赠 1200 笔；支出 45 笔。
- 照护计划 10 条；领养交接 4 份；离校领养回访 12 条。

## 九、主要开发约定

- 后端分层：控制器 → 服务 →  mapper / 实体；统一响应体与全局异常处理；权限注解 + 服务层二次校验。
- 数据库变更只新增迁移脚本，不改历史脚本；迁移脚本止于 V37（V2 未使用）。
- 附件读取走鉴权接口；公开接口使用独立 DTO，不返回内部备注、联系方式与审核意见；操作日志记录操作人、对象、前后值与请求号。

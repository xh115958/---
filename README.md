# 校园菜品评价与推荐系统（食光）

Vue 3 + Spring Boot 3 + MySQL 8 毕业设计项目。围绕「学生找菜与真实评价 → 内容审核 → 食安整改工单闭环 → 食堂负责人验收 → 推荐埋点评估」构建业务闭环，并在 v1.2 补齐企业级工程能力。

## 功能亮点

### 核心业务
- 菜品浏览筛选、多维评分评价（口味/分量/性价比/卫生）、收藏、举报、内容审核。
- 混合推荐引擎：内容画像（CONTENT）+ 协同过滤（CF）+ 热门兜底（HOT）+ 规则（RULE），每条推荐带可解释理由。
- 商家端：经营概览、菜品增删改、评价回复与趋势。
- 管理端：数据看板（评价趋势/评分分布/热度排行/食堂满意度）。

### 企业级能力（v1.2）
- **RBAC + 数据权限 + 操作审计**：4 个内置角色、15 个权限点；数据范围 ALL/CANTEEN/STALL/SELF；ADMIN 防锁死；`/api` 写操作自动记录审计日志（成功/失败、耗时、IP）。
- **消息通知中心**：审核结果、商家回复、举报处理、工单流转与超时升级通知；顶栏未读角标 + `/notifications` 消息页。
- **Redis 缓存 + 对象存储**：公开统计、食堂列表、相似推荐、角色权限缓存（Redis 不可用自动降级本地）；文件上传走 MinIO/S3 兼容存储，失败回退本地。
- **食安整改工单状态机 + 超时升级**：评价关键词/低分自动建单 → 商家整改 → 负责人验收/退回 → 关闭归档；定时扫描超时工单自动升级；全程流转日志。
- **推荐埋点评估看板**：首页推荐点击埋点回写曝光并记录反馈；后台展示曝光、点击、CTR、策略对比、趋势与 Top 菜品。
- **AI 智能问答助手（预留）**：`AiChatProvider` 接口 + Mock Provider，前端浮窗可对话；后续新增 Provider 即可接入真实大模型。
- **美食积分体系**：评价通过审核 +10（带图再 +5）、评价获赞 +2/赞（每日上限 20 分，取消点赞扣回）、举报成立 +20；评价被删除/隐藏/驳回扣回对应奖励；积分商城兑换权益生成核销码；个人中心 `/me?tab=points` 展示余额、等级进度、规则、流水、商城、兑换记录与美食达人榜。
- **测试与 CI**：JUnit 5 单测 27 个；Postman 集合 31 请求 / 60 断言；Newman 输出 JSON/JUnit/HTML 报告；本地 CI 脚本与 GitHub Actions。

## 目录结构

```
campus-dish/
├── backend/                 Spring Boot 3 后端（JWT、RBAC、工单、缓存、对象存储、AI 预留）
├── frontend/                前端源码副本（开发目录：D:\VS\XH\campus-food-frontend）
├── db/
│   ├── schema.sql           建库建表脚本（26 张表）
│   ├── data.sql             演示数据（6 用户、4 角色、3 工单、推荐埋点、积分演示数据等）
│   └── upgrade-20261230-points.sql  已有环境的积分表增量升级脚本（不删数据）
├── docs/
│   ├── 01-数据库设计.md
│   ├── 02-接口清单.md
│   ├── 03-后端骨架说明.md
│   └── 04-企业级能力与上线部署.md   ← 六项能力设计、测试、部署与答辩速答
├── test/
│   ├── postman/             Postman 集合与环境
│   └── reports/             Newman 回归报告（html/json/xml）
├── scripts/
│   ├── smoke-test.ps1       原有全接口冒烟脚本（v1.1）
│   ├── run-newman.ps1       Newman 接口回归（含 HTML 报告）
│   └── ci-local.ps1         本地 CI：后端单测+打包、前端构建、可选 Newman
└── .github/workflows/ci.yml GitHub Actions：后端单测/打包/启动/Newman + 前端构建
```

## 本地启动

### 0. 依赖服务
| 服务 | 地址 | 启动 |
|---|---|---|
| MySQL 8.0 | 3306 | `D:\DevEnv\start-mysql.bat`（root / 123456） |
| Redis 5 | 6379 | `D:\DevEnv\redis\redis-server.exe D:\DevEnv\redis\redis.windows.conf` |
| S3 兼容对象存储（本地用 moto mock） | 9000 | `D:\DevEnv\s3mock\venv\Scripts\moto_server.exe -H 127.0.0.1 -p 9000` |

> Redis/对象存储不可用不影响主流程：缓存自动降级本地，上传自动回退本地目录。生产环境使用真实 MinIO，配置环境变量见 `docs/04-企业级能力与上线部署.md`。

### 1. 导入数据库
```powershell
$mysql = "D:\DevEnv\mysql-8.0.28\bin\mysql.exe"
& $mysql -u root -p123456 --default-character-set=utf8mb4 -e "source D:/Projects/campus-dish/db/schema.sql"
& $mysql -u root -p123456 --default-character-set=utf8mb4 campus_dish -e "source D:/Projects/campus-dish/db/data.sql"
```

### 2. 启动后端
```powershell
cd D:\Projects\campus-dish\backend
$env:JAVA_HOME = "D:\DevEnv\jdk-21"
D:\DevEnv\maven-3.9.16\bin\mvn.cmd clean package
java -Dfile.encoding=UTF-8 -jar target\campus-dish-backend-1.0.0.jar
```
- 接口：`http://localhost:8080`
- 在线文档：`http://localhost:8080/doc.html`
- 系统状态：`GET /api/admin/system/status`（缓存引擎、命中率、对象存储 provider）

### 3. 启动前端
```powershell
cd D:\VS\XH\campus-food-frontend
npm run dev      # http://localhost:5173
# 生产构建：npm run build → dist/
```
前端 `.env` 已设置 `VITE_USE_MOCK=false`；`vite.config.js` 将 `/api`、`/uploads` 代理到 `8080`。

## 测试与 CI

```powershell
# 后端单测（16/16 通过）
cd D:\Projects\campus-dish\backend
$env:JAVA_HOME = "D:\DevEnv\jdk-21"
D:\DevEnv\maven-3.9.16\bin\mvn.cmd test

# 接口回归（后端需已启动；会写入测试数据，演示前建议重导 db/schema.sql + db/data.sql）
pwsh -NoProfile -File D:\Projects\campus-dish\scripts\run-newman.ps1

# 本地 CI：后端单测+打包 + 前端构建；加 -RunNewman 额外跑接口回归
pwsh -NoProfile -File D:\Projects\campus-dish\scripts\ci-local.ps1
```
最近验证结果：后端单测 16/16 通过；Newman 31 请求 / 60 断言全部通过；前端 `npm run build` 成功；三端页面浏览器联调通过（含推荐点击埋点、工单状态流转、通知已读、AI 助手问答）。

报告位置：`test/reports/newman-report.html`、`.json`、`.xml`；GitHub 每次推送由 `.github/workflows/ci.yml` 自动执行。

## 演示账号

| 账号 | 密码 | 角色 | 说明 |
|---|---|---|---|
| `admin` | `admin123` | 管理员 | 全部权限，审核、工单、RBAC、审计、推荐评估 |
| `20210101` | `123456` | 学生（张三） | 有个性化推荐与评价数据 |
| `20210102` | `123456` | 学生（李四） | 普通学生 |
| `20210103` | `123456` | 学生（王五） | 普通学生 |
| `merchant01` | `123456` | 商家 | 川味小炒窗口（stall 1） |
| `canteen01` | `123456` | 食堂负责人 | 第一食堂（canteen 1），仅看本食堂工单 |

> 推荐冷启动：匿名访问 `/api/recommend/home` 或注册新学号，评价数不足时自动降级为热门/规则推荐。

## 文档

- [数据库设计](docs/01-数据库设计.md)
- [接口清单](docs/02-接口清单.md)
- [后端骨架说明](docs/03-后端骨架说明.md)
- [企业级能力与上线部署（v1.2）](docs/04-企业级能力与上线部署.md)
- [项目交接说明](docs/05-项目交接说明.md)

## Git 仓库

`git@github.com:xh115958/---.git`（`main` 分支）。本项目所有开发、数据库脚本、文档与测试均在仓库内维护；`frontend/` 为前端源码同步副本。
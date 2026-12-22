# 校园菜品评价与推荐系统

Vue3 + Spring Boot 3 毕业设计项目。功能覆盖菜品浏览筛选、多维评分评价、内容审核、混合推荐与数据看板。

## 目录结构

```
campus-dish/
├── db/
│   ├── schema.sql        建库建表脚本（14 张表）
│   └── data.sql          演示数据 + 评分统计重算
├── docs/
│   ├── 01-数据库设计.md      表结构、关系、设计决策说明
│   ├── 02-接口清单.md        前后端契约（v1.0 的 48 个接口 + 为对接真实前端补齐的 8 个接口）
│   └── 03-后端骨架说明.md    后端实现说明：包结构、业务规则、接口总览、启动与测试
├── backend/              Spring Boot 后端（已完成，113 个 Java 文件、64+ 接口）
├── frontend/             （占位）真实前端工程位于 D:\VS\XH\campus-food-frontend
└── scripts/
    └── smoke-test.ps1    后端全接口冒烟测试（115 项断言）
```

## 第一步：导入数据库

需要 MySQL 8.0+。首次导入：

```bash
mysql -u root -p < db/schema.sql
mysql -u root -p < db/data.sql
```

验证：

```sql
USE campus_dish;
SELECT id, name, avg_score, review_count FROM dish ORDER BY avg_score DESC LIMIT 5;
```

应能看到宫保鸡丁、番茄牛腩面等菜品带上了评分，`review_count` 不为 0。

## 第二步：启动后端

```powershell
# 确保 MySQL 在跑（本机免安装版）
D:\DevEnv\start-mysql.bat

cd D:\Projects\campus-dish\backend
mvn clean package -DskipTests
java -jar target\campus-dish-backend-1.0.0.jar
```

启动后：

- 接口地址：`http://localhost:8080`
- 在线文档（Knife4j）：`http://localhost:8080/doc.html` —— 先调 `/api/auth/login` 拿 token，点右上角 Authorize 粘贴即可调试全部接口
- 上传图片：`http://localhost:8080/uploads/yyyy/MM/xxx.png`

冒烟测试（脚本会写入测试数据，跑完请重导 `schema.sql` + `data.sql` 恢复）：

```powershell
pwsh -NoProfile -File D:\Projects\campus-dish\scripts\smoke-test.ps1
```

最近一次结果：**PASS 115 / FAIL 0**。

## 第三步：启动前端（真实后端联调）

前端工程位于 `D:\VS\XH\campus-food-frontend`（Vue 3 + Vite + Pinia + Element Plus + ECharts），已原地改造为对接真实后端：
`.env` 中 `VITE_USE_MOCK=false`，`src/api/index.js` 内置 VO → 页面字段适配层，`vite.config.js` 将 `/api`、`/uploads` 代理到 `http://localhost:8080`。

```powershell
cd D:\VS\XH\campus-food-frontend
npm run dev          # http://localhost:5173
# 或 npm run build 产物在 dist/，由 Nginx 托管并把 /api、/uploads 反代到 8080
```

三端（学生 / 商家 / 管理员）页面、交互均走真实接口，已用内置浏览器逐页验证无报错。

### 为对接前端补齐的后端接口（v1.1）

| 接口 | 说明 |
|---|---|
| `GET /api/reviews/feed?limit=6` | 公开：全站最新已通过评价（首页「大家都在吃」） |
| `GET /api/stats/public` | 公开：平台概览（食堂/窗口/菜品/用户/评价数、平均分、好评率） |
| `review` 表新增 `reply`、`reply_time` 字段 | 商家回复评价（`ReviewVO` 增加 `reply/replyTime/dishImage/dishPrice`） |
| `PUT /api/merchant/reviews/{id}/reply`、`DELETE .../reply` | 商家回复 / 删除回复（校验菜品归属窗口，仅可回复已通过评价） |
| `DELETE /api/merchant/dishes/{id}` | 删除菜品（无评价物理删除；有评价自动改为下架保留） |
| `GET /api/merchant/trend?days=7` | 商家近 N 天评价数与好评率趋势 |
| `GET /api/admin/stats/canteens` | 管理端各食堂满意度（口味/性价比/卫生/综合分/好评率） |
| `PUT /api/admin/users/{id}/reset-password` | 管理员重置用户密码为 `123456`（不能重置自己） |

## 演示账号

| 账号 | 密码 | 角色 | 说明 |
|---|---|---|---|
| admin | admin123 | 管理员 | 审核、举报、看板 |
| 20210101 | 123456 | 学生 | 有 11 条评价，可看到个性化推荐（CF + CONTENT） |
| 20210102 | 123456 | 学生 | 普通学生 |
| 20210103 | 123456 | 学生 | 普通学生 |
| merchant01 | 123456 | 商家 | 绑定窗口「川味小炒」（菜品 1–4） |

> 想看冷启动效果：直接匿名访问 `/api/recommend/home`，或注册一个新学号再调 `/api/recommend/for-you`（评价数 < 3 自动降级为热门推荐）。

## 开发路线

- [x] **第 1 步**：项目结构 + 数据库设计与建表 + 接口契约
- [x] **第 2 步**：后端工程骨架（Spring Boot 3 + MyBatis-Plus + JWT + 统一响应）+ 登录注册
- [x] **第 3 步**：菜品 / 食堂 / 窗口浏览接口（含 Knife4j 在线文档）
- [x] **第 4 步**：评价、收藏、文件上传 + 统计字段同步
- [x] **第 5 步**：管理端审核与看板接口（含商家端）
- [x] **第 6 步**：推荐模块（内容 + 协同过滤 + 热门兜底 + 可解释理由 + 反馈埋点）
- [x] **第 7 步**：Vue3 前端页面（已完成，位于 `D:\VS\XH\campus-food-frontend`，原为 Mock 演示）
- [x] **第 8 步**：前后端联调（前端适配真实接口，三端页面浏览器验证通过）
- [ ] **第 9 步**：Postman / Newman 接口测试与报告
- [ ] **第 10 步**：云服务器部署上线

## 本地环境

项目根目录为 `D:\Projects\campus-dish`，开发工具统一放在 `D:\DevEnv`。详细路径、启动命令见 `D:\DevEnv\环境说明.md`。

| 工具 | 版本 | 状态 |
|---|---|---|
| Node.js / npm | 22.23.2 / 10.9.8 | 已安装 |
| JDK | OpenJDK 21.0.2 | 已安装（`D:\DevEnv\jdk-21`） |
| Maven | 3.9.16 | 已安装（`D:\DevEnv\maven-3.9.16`，阿里云镜像） |
| MySQL | 8.0.28 | 已安装并运行（`D:\DevEnv\mysql-8.0.28`，root/123456） |
| Git | — | 未安装 |

数据库 `campus_dish` 已完成导入。后端与前端均已完成并通过联调（后端 8080，前端 `npm run dev` 5173）。
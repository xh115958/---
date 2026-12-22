# 食光 · 校园菜品评价与推荐系统（前端）

> Vue 3 + Vite + Pinia + Vue Router + Element Plus + ECharts + Axios
> 软件工程专业毕业设计 · 前端工程

一个「学生 / 商家 / 管理员」三端合一的校园食堂评价与推荐系统前端。
**已对接真实 Spring Boot 后端**（`D:\Projects\campus-dish\backend`，`http://localhost:8080`）：
`.env` 中 `VITE_USE_MOCK=false`，`src/api/index.js` 内置「后端 VO → 页面字段」适配层；
Mock 服务仍保留在 `src/mock`，把 `VITE_USE_MOCK` 改回 `true` 即可离线演示。

## 页面预览

| 首页 | 找菜 |
| --- | --- |
| ![首页](preview/01-home.png) | ![找菜](preview/02-dishes.png) |

| 菜品详情 | 管理端数据看板 |
| --- | --- |
| ![菜品详情](preview/03-dish-detail.png) | ![管理端看板](preview/06-admin-dashboard.png) |

更多截图见 `preview/`：登录页、个人中心口味画像、商家后台、评价审核。

---

## 一、快速开始

```bash
# 先启动后端（D:\Projects\campus-dish\backend，8080）与 MySQL
cd D:\VS\XH\campus-food-frontend
npm install
npm run dev          # http://localhost:5173（/api、/uploads 已代理到 8080）
```

打包与本地预览：

```bash
npm run build        # 产物在 dist/，部署时 Nginx 托管 dist 并把 /api、/uploads 反代到 8080
npm run preview
```

### 演示账号（登录页可一键填充，与后端 data.sql 一致）

| 角色 | 账号 | 密码 | 进入页面 |
| --- | --- | --- | --- |
| 学生 | `20210101` | `123456` | 首页 / 个人中心（张三，有 11 条评价） |
| 商家 | `merchant01` | `123456` | 商家后台（川味小炒） |
| 管理员 | `admin` | `admin123` | 管理后台 |

---

## 二、功能清单

### 学生端
- **首页**：Hero 搜索、平台数据、猜你喜欢（带推荐理由）、按食堂逛、本周热榜、实时评价流
- **找菜**：食堂 / 分类 / 口味标签 / 价格区间四维筛选，综合推荐、热度、价格排序，分页与空状态
- **菜品详情**：大图、多维评分条（口味 / 性价比 / 卫生）、辣度与标签、评价列表（全部 / 有图 / 好评 / 待改进）、点赞与举报、写评价（多维打分）
- **个人中心**：口味画像雷达图（由真实评价与口味偏好计算）、近 7 天活跃度、关键词、想吃清单、我的评价（含审核状态）

### 商家端
- 经营概览：4 项 KPI、近 7 天好评率趋势、评价关键词统计、热销菜品、待处理评价
- 菜品管理：列表检索、上/下架开关、新增 / 编辑 / 删除（走真实接口，分类与窗口来自后端）
- 评价与回复：待回复 / 已回复 / 差评筛选，回复与修改回复

### 管理端
- 数据看板：评价量趋势、评分分布环形图、菜品热度排行、各食堂满意度雷达图（后端按食堂聚合）、待审核提醒
- 评价审核：风险提示、通过 / 驳回、处理计数、审核完毕空状态
- 用户管理：角色与状态筛选、限制/解禁登录、一键重置密码为 123456

### 推荐引擎（前端体现）
每张推荐卡片都带**可解释理由**（如「你最近给川湘菜打了 5 次 4 星以上」），
菜品详情页单独展示「为什么推荐给你」，对应后端内容画像 + 协同过滤 + 规则兜底三层策略。

---

## 三、目录结构

```
campus-food-frontend
├─ public/img/                 # 本地菜品图（已内置，离线可用）
├─ src
│  ├─ api
│  │  ├─ request.js            # axios 实例、JWT 注入、响应拦截
│  │  └─ index.js              # 统一接口出口，mock / 真实后端一键切换
│  ├─ mock
│  │  ├─ data.js               # 12 道菜、16 条评价、3 个食堂、看板数据
│  │  └─ index.js              # 带持久化的 Mock 服务层
│  ├─ stores                    # Pinia：user / favorite
│  ├─ router                    # 路由与登录、角色守卫
│  ├─ layouts                   # SiteLayout（前台）/ ConsoleLayout（后台）
│  ├─ components                # DishCard / RatingStars / ReviewItem / Chart / EmptyState …
│  ├─ views
│  │  ├─ Home.vue  DishList.vue  DishDetail.vue  Login.vue  Profile.vue
│  │  ├─ merchant/  Dashboard / Dishes / Reviews
│  │  └─ admin/     Dashboard / Audit / Users
│  └─ styles/main.css           # 设计令牌 + Element Plus 主题精修
├─ .env.example
└─ vite.config.js
```

---

## 四、设计说明（答辩可讲）

**视觉**：暖米色底（`#FAF6EF`）+ 橘红主色（`#F05423`）+ 大圆角卡片与柔和阴影，
标题用大字号负字距制造编辑感，避免直接套用 Element Plus 默认皮肤。

**工程**：
- 接口层用 `api/index.js` 做统一出口，`VITE_USE_MOCK` 控制走 Mock 还是 axios，页面零改动切换
- Mock 层把收藏、点赞、新增评价、上下架、审核结果写入 `localStorage`，刷新不丢，演示更真实
- 路由级懒加载 + `meta.requiresAuth / role` 守卫，越权自动跳回各自首页
- 图表统一封装 `Chart.vue`，`ResizeObserver` 自适应，组件卸载时 `dispose` 防内存泄漏

---

## 五、对接真实后端（当前默认）

已在 `.env` 中配置：`VITE_USE_MOCK=false`、`VITE_API_BASE=/api`；`vite.config.js` 把 `/api` 与 `/uploads` 代理到 `http://localhost:8080`。
后端统一返回 `{ code, message, data }`，`src/api/request.js` 注入 `Authorization: Bearer <token>`，`code !== 200` 时抛出带 `code` 的错误；`src/api/index.js` 负责把后端返回适配成页面原有字段（如 `rating ← avgScore`、`dimensions ← scoreTaste/scorePrice/scoreHygiene`、`saleCount ← 热度指数`）。

页面实际调用的真实接口：

| 页面功能 | 真实后端接口 |
| --- | --- |
| 登录 | `POST /auth/login`（username/password），商家额外取 `/merchant/stalls` 补充窗口信息 |
| 首页 | `GET /recommend/home`、`GET /stats/public`、`GET /reviews/feed?limit=4`、`GET /canteens` |
| 找菜 | `GET /dishes/filters`、`GET /canteens`、`GET /dishes?keyword&canteenId&category&tagIds&minPrice&maxPrice&sort&page&size` |
| 菜品详情 | `GET /dishes/{id}`、`GET /dishes/{id}/reviews`、`GET /recommend/similar/{id}`、`POST/DELETE /favorites/{dishId}` |
| 写评价 / 点赞 / 举报 | `POST /reviews`、`POST|DELETE /reviews/{id}/like`、`POST /reviews/{id}/report` |
| 个人中心 | `GET /users/me/taste`、`GET /users/me/stats`、`GET /reviews/mine`、`GET /favorites` |
| 商家看板 / 趋势 | `GET /merchant/stats`、`GET /merchant/trend?days=7`、`GET /merchant/dishes`、`GET /merchant/dishes/{id}/reviews` |
| 商家菜品管理 | `GET /merchant/stalls`、`POST /merchant/dishes`、`PUT /merchant/dishes/{id}`、`PUT /merchant/dishes/{id}/status`、`DELETE /merchant/dishes/{id}` |
| 商家回复 | `PUT /merchant/reviews/{id}/reply` |
| 管理看板 | `GET /admin/stats/overview`、`/trend?days=14`、`/score-distribution`、`/ranking?topN=6`、`/canteens` |
| 评价审核 | `GET /admin/reviews?status=0`、`PUT /admin/reviews/{id}/audit` |
| 用户管理 | `GET /admin/users`、`PUT /admin/users/{id}/status`、`PUT /admin/users/{id}/reset-password` |

---

## 六、后续可扩展

- 接入 WebSocket 展示实时排队热度
- 评价图片上传（对接对象存储）
- 推荐结果 A/B 对比页，把「推荐记录表」的命中率做成可视化，答辩更有说服力
- 移动端 H5 / 小程序复用同一套接口
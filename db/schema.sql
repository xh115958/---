-- =============================================================
-- 校园菜品评价与推荐系统 —— 数据库建表脚本
-- 数据库：MySQL 8.0+
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci
-- 说明：全脚本可重复执行（先建库，再按依赖顺序建表）
-- =============================================================

CREATE DATABASE IF NOT EXISTS `campus_dish`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE `campus_dish`;

-- 如需清空重建（会丢数据，谨慎）：
-- DROP DATABASE IF EXISTS `campus_dish`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. 用户表
-- 角色：STUDENT 学生 / MERCHANT 商家 / ADMIN 管理员 / CANTEEN_MANAGER 食堂负责人
-- canteen_id 用于 CANTEEN_MANAGER 的数据权限（仅能管理所属食堂）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`    VARCHAR(50)     NOT NULL                COMMENT '学号 / 登录账号',
  `password`    VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 加密后的密码',
  `nickname`    VARCHAR(50)     NOT NULL                COMMENT '昵称',
  `avatar`      VARCHAR(255)    DEFAULT NULL            COMMENT '头像地址',
  `phone`       VARCHAR(20)     DEFAULT NULL            COMMENT '手机号',
  `role`        VARCHAR(20)     NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/MERCHANT/ADMIN/CANTEEN_MANAGER',
  `canteen_id`  BIGINT UNSIGNED DEFAULT NULL            COMMENT '所属食堂ID（CANTEEN_MANAGER 数据权限范围）',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1正常 0禁用',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role_status` (`role`, `status`),
  KEY `idx_canteen` (`canteen_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- -------------------------------------------------------------
-- 2. 食堂表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `canteen`;
CREATE TABLE `canteen` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '食堂ID',
  `name`        VARCHAR(50)     NOT NULL                COMMENT '食堂名称',
  `address`     VARCHAR(100)    DEFAULT NULL            COMMENT '所在位置',
  `floor`       TINYINT         DEFAULT 1               COMMENT '楼层',
  `open_time`   TIME            DEFAULT '07:00:00'      COMMENT '营业开始时间',
  `close_time`  TIME            DEFAULT '20:00:00'      COMMENT '营业结束时间',
  `cover_img`   VARCHAR(255)    DEFAULT NULL            COMMENT '封面图',
  `description` VARCHAR(255)    DEFAULT NULL            COMMENT '简介',
  `sort`        INT             NOT NULL DEFAULT 0      COMMENT '排序值，越小越靠前',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1营业 0停业',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_status_sort` (`status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '食堂表';

-- -------------------------------------------------------------
-- 3. 窗口（档口）表，与商家账号绑定
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `stall`;
CREATE TABLE `stall` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '窗口ID',
  `canteen_id`  BIGINT UNSIGNED NOT NULL                COMMENT '所属食堂ID',
  `owner_id`    BIGINT UNSIGNED DEFAULT NULL            COMMENT '商家用户ID（user.id）',
  `name`        VARCHAR(50)     NOT NULL                COMMENT '窗口名称',
  `description` VARCHAR(255)    DEFAULT NULL            COMMENT '窗口简介',
  `cover_img`   VARCHAR(255)    DEFAULT NULL            COMMENT '封面图',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1营业 0关闭',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_canteen` (`canteen_id`),
  KEY `idx_owner` (`owner_id`),
  CONSTRAINT `fk_stall_canteen` FOREIGN KEY (`canteen_id`) REFERENCES `canteen` (`id`) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '食堂窗口表';

-- -------------------------------------------------------------
-- 4. 标签表（口味 / 餐类 / 饮食需求，用于筛选与内容推荐）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `tag`;
CREATE TABLE `tag` (
  `id`     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '标签ID',
  `name`   VARCHAR(20)     NOT NULL                COMMENT '标签名：麻辣/清淡/减脂/素食…',
  `type`   VARCHAR(20)     NOT NULL DEFAULT 'FLAVOR' COMMENT '类型：FLAVOR口味 DIET饮食需求 CATEGORY餐类',
  `sort`   INT             NOT NULL DEFAULT 0      COMMENT '排序值',
  `status` TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1启用 0停用',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name_type` (`name`, `type`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜品标签表';

-- -------------------------------------------------------------
-- 5. 菜品表
-- 说明：avg_score / review_count / favorite_count 为冗余统计字段，
--       评价新增或审核通过时同步更新，避免列表页每次都聚合计算。
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `dish`;
CREATE TABLE `dish` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '菜品ID',
  `stall_id`       BIGINT UNSIGNED NOT NULL                COMMENT '所属窗口ID',
  `canteen_id`     BIGINT UNSIGNED NOT NULL                COMMENT '所属食堂ID（冗余，便于按食堂筛选）',
  `name`           VARCHAR(50)     NOT NULL                COMMENT '菜品名称',
  `price`          DECIMAL(8, 2)   NOT NULL DEFAULT 0.00   COMMENT '价格（元）',
  `cover_img`      VARCHAR(255)    DEFAULT NULL            COMMENT '主图',
  `description`    VARCHAR(500)    DEFAULT NULL            COMMENT '菜品描述',
  `category`       VARCHAR(30)     DEFAULT '荤菜'          COMMENT '餐类：主食/荤菜/素菜/汤品/饮品/小吃',
  `spicy_level`    TINYINT         NOT NULL DEFAULT 0      COMMENT '辣度：0不辣 1微辣 2中辣 3重辣',
  `avg_score`      DECIMAL(3, 2)   NOT NULL DEFAULT 0.00   COMMENT '综合平均分（1-5）',
  `score_taste`    DECIMAL(3, 2)   NOT NULL DEFAULT 0.00   COMMENT '口味平均分',
  `score_price`    DECIMAL(3, 2)   NOT NULL DEFAULT 0.00   COMMENT '性价比平均分',
  `score_hygiene`  DECIMAL(3, 2)   NOT NULL DEFAULT 0.00   COMMENT '卫生平均分',
  `review_count`   INT             NOT NULL DEFAULT 0      COMMENT '有效评价数',
  `favorite_count` INT             NOT NULL DEFAULT 0      COMMENT '收藏数',
  `status`         TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1上架 0下架',
  `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_stall` (`stall_id`),
  KEY `idx_canteen_status` (`canteen_id`, `status`),
  KEY `idx_score` (`avg_score`),
  KEY `idx_name` (`name`),
  CONSTRAINT `fk_dish_stall` FOREIGN KEY (`stall_id`) REFERENCES `stall` (`id`) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜品表';

-- -------------------------------------------------------------
-- 6. 菜品-标签关联表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `dish_tag`;
CREATE TABLE `dish_tag` (
  `dish_id` BIGINT UNSIGNED NOT NULL COMMENT '菜品ID',
  `tag_id`  BIGINT UNSIGNED NOT NULL COMMENT '标签ID',
  PRIMARY KEY (`dish_id`, `tag_id`),
  KEY `idx_tag` (`tag_id`),
  CONSTRAINT `fk_dt_dish` FOREIGN KEY (`dish_id`) REFERENCES `dish` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_dt_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜品标签关联表';

-- -------------------------------------------------------------
-- 7. 评价表
-- 一个用户对一个菜品只能有一条主评价（uk_user_dish），
-- 评分统一 1-5 星，其中综合分由三个维度加权计算后写入。
-- 审核状态：0待审核 1已通过 2已拒绝 3已隐藏
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  `user_id`       BIGINT UNSIGNED NOT NULL                COMMENT '评价用户ID',
  `dish_id`       BIGINT UNSIGNED NOT NULL                COMMENT '菜品ID',
  `score_taste`   TINYINT         NOT NULL DEFAULT 5      COMMENT '口味评分 1-5',
  `score_price`   TINYINT         NOT NULL DEFAULT 5      COMMENT '性价比评分 1-5',
  `score_hygiene` TINYINT         NOT NULL DEFAULT 5      COMMENT '卫生评分 1-5',
  `score_overall` DECIMAL(3, 2)   NOT NULL DEFAULT 5.00   COMMENT '综合评分（加权/均值）',
  `content`       VARCHAR(500)    DEFAULT NULL            COMMENT '评价内容',
  `is_anonymous`  TINYINT         NOT NULL DEFAULT 0      COMMENT '是否匿名：1是 0否',
  `like_count`    INT             NOT NULL DEFAULT 0      COMMENT '点赞数',
  `status`        TINYINT         NOT NULL DEFAULT 0      COMMENT '审核状态：0待审核 1通过 2拒绝 3隐藏',
  `audit_remark`  VARCHAR(200)    DEFAULT NULL            COMMENT '审核备注',
  `audit_time`    DATETIME        DEFAULT NULL            COMMENT '审核时间',
  `reply`         VARCHAR(500)    DEFAULT NULL            COMMENT '商家回复内容',
  `reply_time`    DATETIME        DEFAULT NULL            COMMENT '商家回复时间',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_dish` (`user_id`, `dish_id`),
  KEY `idx_dish_status_time` (`dish_id`, `status`, `create_time`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  CONSTRAINT `fk_review_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_review_dish` FOREIGN KEY (`dish_id`) REFERENCES `dish` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜品评价表';

-- -------------------------------------------------------------
-- 8. 评价图片表（一文多图）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `review_image`;
CREATE TABLE `review_image` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `review_id`  BIGINT UNSIGNED NOT NULL                COMMENT '评价ID',
  `url`        VARCHAR(255)    NOT NULL                COMMENT '图片地址',
  `sort`       INT             NOT NULL DEFAULT 0      COMMENT '排序值',
  `create_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_review` (`review_id`),
  CONSTRAINT `fk_img_review` FOREIGN KEY (`review_id`) REFERENCES `review` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评价图片表';

-- -------------------------------------------------------------
-- 9. 评价点赞表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `review_like`;
CREATE TABLE `review_like` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `review_id`   BIGINT UNSIGNED NOT NULL COMMENT '评价ID',
  `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '点赞用户ID',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_user` (`review_id`, `user_id`),
  KEY `idx_user` (`user_id`),
  CONSTRAINT `fk_like_review` FOREIGN KEY (`review_id`) REFERENCES `review` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评价点赞表';

-- -------------------------------------------------------------
-- 10. 菜品收藏表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `favorite`;
CREATE TABLE `favorite` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `dish_id`     BIGINT UNSIGNED NOT NULL COMMENT '菜品ID',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_dish` (`user_id`, `dish_id`),
  KEY `idx_dish` (`dish_id`),
  CONSTRAINT `fk_fav_dish` FOREIGN KEY (`dish_id`) REFERENCES `dish` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜品收藏表';

-- -------------------------------------------------------------
-- 11. 举报表（评价/菜品/用户）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `report`;
CREATE TABLE `report` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT UNSIGNED NOT NULL                COMMENT '举报人ID',
  `target_type`  VARCHAR(20)     NOT NULL                COMMENT '举报对象类型：REVIEW/DISH/USER',
  `target_id`    BIGINT UNSIGNED NOT NULL                COMMENT '举报对象ID',
  `reason`       VARCHAR(200)    NOT NULL                COMMENT '举报原因',
  `status`       TINYINT         NOT NULL DEFAULT 0      COMMENT '处理状态：0待处理 1已处理 2已驳回',
  `handle_remark` VARCHAR(200)   DEFAULT NULL            COMMENT '处理备注',
  `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_status_time` (`status`, `create_time`),
  KEY `idx_target` (`target_type`, `target_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '举报表';

-- -------------------------------------------------------------
-- 12. 用户口味画像表（推荐冷启动与内容推荐的基础数据）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `user_taste`;
CREATE TABLE `user_taste` (
  `user_id`        BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `spicy_pref`     TINYINT         NOT NULL DEFAULT 1      COMMENT '辣度偏好 0-3',
  `price_min`      DECIMAL(8, 2)   NOT NULL DEFAULT 5.00   COMMENT '可接受最低价',
  `price_max`      DECIMAL(8, 2)   NOT NULL DEFAULT 20.00  COMMENT '可接受最高价',
  `prefer_tags`    VARCHAR(200)    DEFAULT NULL            COMMENT '偏好标签ID，逗号分隔',
  `avg_score_given` DECIMAL(3, 2)  NOT NULL DEFAULT 4.00   COMMENT '该用户给出的平均分（判断评分严格程度）',
  `review_count`   INT             NOT NULL DEFAULT 0      COMMENT '评价次数',
  `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  CONSTRAINT `fk_taste_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户口味画像表';

-- -------------------------------------------------------------
-- 13. 推荐记录表（曝光与反馈埋点，用于策略命中率、CTR 评估看板）
-- 曝光：strategy = CONTENT/CF/HOT/RULE；反馈：strategy = FEEDBACK
-- 点击推荐卡片时会把对应曝光行的 clicked 置 1，同时写入一条 FEEDBACK 记录
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `recommend_log`;
CREATE TABLE `recommend_log` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT UNSIGNED NOT NULL             COMMENT '被推荐用户ID',
  `dish_id`      BIGINT UNSIGNED NOT NULL             COMMENT '推荐菜品ID',
  `strategy`     VARCHAR(20)     NOT NULL             COMMENT '策略：CONTENT/CF/HOT/RULE；反馈：FEEDBACK',
  `score`        DOUBLE          NOT NULL DEFAULT 0   COMMENT '推荐得分',
  `reason`       VARCHAR(200)    DEFAULT NULL         COMMENT '推荐理由（展示给用户）',
  `clicked`      TINYINT         NOT NULL DEFAULT 0   COMMENT '该次曝光是否产生点击：1是 0否',
  `clicked_time` DATETIME        DEFAULT NULL         COMMENT '点击时间',
  `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  KEY `idx_dish` (`dish_id`),
  KEY `idx_strategy_time` (`strategy`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '推荐记录表';

-- -------------------------------------------------------------
-- 14. 公告 / 轮播图表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title`       VARCHAR(100)    NOT NULL                COMMENT '标题',
  `content`     VARCHAR(1000)   DEFAULT NULL            COMMENT '正文内容',
  `cover_img`   VARCHAR(255)    DEFAULT NULL            COMMENT '配图（轮播图用）',
  `type`        VARCHAR(20)     NOT NULL DEFAULT 'NOTICE' COMMENT '类型：NOTICE公告 BANNER轮播',
  `sort`        INT             NOT NULL DEFAULT 0      COMMENT '排序值',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1发布 0下线',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_type_status_sort` (`type`, `status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告与轮播图表';

-- -------------------------------------------------------------
-- 15. 系统角色表（RBAC：角色 + 数据权限范围）
-- data_scope：ALL 全部 / CANTEEN 本食堂 / STALL 本窗口 / SELF 仅本人
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(30)     NOT NULL                COMMENT '角色编码，与 user.role 对应',
  `name`        VARCHAR(50)     NOT NULL                COMMENT '角色名称',
  `description` VARCHAR(200)    DEFAULT NULL            COMMENT '角色说明',
  `data_scope`  VARCHAR(20)     NOT NULL DEFAULT 'SELF' COMMENT '数据权限：ALL/CANTEEN/STALL/SELF',
  `builtin`     TINYINT         NOT NULL DEFAULT 1      COMMENT '是否内置角色：1是 0否',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1启用 0停用',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统角色表';

-- -------------------------------------------------------------
-- 16. 权限点表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(60)     NOT NULL                COMMENT '权限编码，如 review:audit',
  `name`        VARCHAR(50)     NOT NULL                COMMENT '权限名称',
  `module`      VARCHAR(30)     NOT NULL                COMMENT '所属模块',
  `description` VARCHAR(200)    DEFAULT NULL            COMMENT '说明',
  `sort`        INT             NOT NULL DEFAULT 0      COMMENT '排序值',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限点表';

-- -------------------------------------------------------------
-- 17. 角色-权限关联表
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `sys_role_permission`;
CREATE TABLE `sys_role_permission` (
  `role_id`       BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
  `permission_id` BIGINT UNSIGNED NOT NULL COMMENT '权限ID',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`role_id`, `permission_id`),
  KEY `idx_permission` (`permission_id`),
  CONSTRAINT `fk_rp_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rp_permission` FOREIGN KEY (`permission_id`) REFERENCES `sys_permission` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色权限关联表';

-- -------------------------------------------------------------
-- 18. 操作审计日志表（只追加，不提供修改/删除接口）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `sys_audit_log`;
CREATE TABLE `sys_audit_log` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT UNSIGNED DEFAULT NULL            COMMENT '操作人ID（匿名请求为空）',
  `username`    VARCHAR(50)     DEFAULT NULL            COMMENT '操作人账号',
  `nickname`    VARCHAR(50)     DEFAULT NULL            COMMENT '操作人昵称',
  `role`        VARCHAR(30)     DEFAULT NULL            COMMENT '操作时角色',
  `module`      VARCHAR(30)     NOT NULL                COMMENT '业务模块',
  `action`      VARCHAR(50)     NOT NULL                COMMENT '操作动作',
  `method`      VARCHAR(10)     NOT NULL                COMMENT 'HTTP 方法',
  `path`        VARCHAR(255)    NOT NULL                COMMENT '请求路径',
  `target_type` VARCHAR(30)     DEFAULT NULL            COMMENT '操作对象类型',
  `target_id`   VARCHAR(50)     DEFAULT NULL            COMMENT '操作对象ID',
  `detail`      VARCHAR(500)    DEFAULT NULL            COMMENT '操作摘要（不含敏感信息）',
  `ip`          VARCHAR(50)     DEFAULT NULL            COMMENT '客户端IP',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '结果：1成功 0失败',
  `error_msg`   VARCHAR(255)    DEFAULT NULL            COMMENT '异常信息',
  `duration_ms` INT             NOT NULL DEFAULT 0      COMMENT '耗时（毫秒）',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_time` (`create_time`),
  KEY `idx_user` (`user_id`),
  KEY `idx_module_time` (`module`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作审计日志表';

-- -------------------------------------------------------------
-- 19. 消息通知中心表
-- type：SYSTEM / REVIEW_AUDIT / MERCHANT_REPLY / REPORT / WORK_ORDER / RESERVATION
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '接收用户ID',
  `type`        VARCHAR(30)     NOT NULL DEFAULT 'SYSTEM' COMMENT '通知类型',
  `title`       VARCHAR(100)    NOT NULL                COMMENT '标题',
  `content`     VARCHAR(500)    DEFAULT NULL            COMMENT '正文',
  `biz_type`    VARCHAR(30)     DEFAULT NULL            COMMENT '业务类型',
  `biz_id`      BIGINT UNSIGNED DEFAULT NULL            COMMENT '业务ID',
  `link`        VARCHAR(255)    DEFAULT NULL            COMMENT '点击跳转路径',
  `is_read`     TINYINT         NOT NULL DEFAULT 0      COMMENT '是否已读：1是 0否',
  `read_time`   DATETIME        DEFAULT NULL            COMMENT '阅读时间',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_read_time` (`user_id`, `is_read`, `create_time`),
  KEY `idx_biz` (`biz_type`, `biz_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '消息通知表';

-- -------------------------------------------------------------
-- 20. 食安 / 整改工单表
-- 状态机：PENDING → PROCESSING → RECTIFIED → CONFIRMED → CLOSED
--          RECTIFIED 验收不通过可回退 PROCESSING
-- source：REVIEW 评价自动触发 / REPORT 举报触发 / MANUAL 人工创建
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `work_order`;
CREATE TABLE `work_order` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_no`      VARCHAR(40)     NOT NULL                COMMENT '工单编号',
  `title`         VARCHAR(120)    NOT NULL                COMMENT '工单标题',
  `type`          VARCHAR(20)     NOT NULL DEFAULT 'RECTIFY' COMMENT '类型：FOOD_SAFETY/HYGIENE/QUALITY/SERVICE/RECTIFY',
  `source`        VARCHAR(20)     NOT NULL DEFAULT 'MANUAL' COMMENT '来源：REVIEW/REPORT/MANUAL',
  `source_id`     BIGINT UNSIGNED DEFAULT NULL            COMMENT '来源业务ID（评价ID等）',
  `canteen_id`    BIGINT UNSIGNED NOT NULL                COMMENT '所属食堂ID（数据权限过滤）',
  `stall_id`      BIGINT UNSIGNED DEFAULT NULL            COMMENT '所属窗口ID',
  `dish_id`       BIGINT UNSIGNED DEFAULT NULL            COMMENT '涉及菜品ID',
  `description`   VARCHAR(1000)   NOT NULL                COMMENT '问题描述',
  `severity`      VARCHAR(20)     NOT NULL DEFAULT 'MEDIUM' COMMENT '严重程度：LOW/MEDIUM/HIGH/CRITICAL',
  `status`        VARCHAR(20)     NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/PROCESSING/RECTIFIED/CONFIRMED/CLOSED',
  `assignee_id`   BIGINT UNSIGNED DEFAULT NULL            COMMENT '指派处理人ID',
  `handler_id`    BIGINT UNSIGNED DEFAULT NULL            COMMENT '实际处理人ID',
  `deadline`      DATETIME        NOT NULL                COMMENT '整改截止时间',
  `measure`       VARCHAR(1000)   DEFAULT NULL            COMMENT '整改措施',
  `result_remark` VARCHAR(500)    DEFAULT NULL            COMMENT '验收/关闭备注',
  `escalate_level` INT            NOT NULL DEFAULT 0      COMMENT '超时升级次数',
  `escalated`     TINYINT         NOT NULL DEFAULT 0      COMMENT '当前是否超时升级：1是 0否',
  `created_by`    BIGINT UNSIGNED DEFAULT NULL            COMMENT '创建人ID（系统自动创建为空）',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `handled_at`    DATETIME        DEFAULT NULL            COMMENT '开始处理时间',
  `closed_at`     DATETIME        DEFAULT NULL            COMMENT '关闭时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_source` (`source`, `source_id`),
  KEY `idx_canteen_status` (`canteen_id`, `status`),
  KEY `idx_stall_status` (`stall_id`, `status`),
  KEY `idx_deadline` (`deadline`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '食安整改工单表';

-- -------------------------------------------------------------
-- 21. 工单流转日志表（状态机每次迁移都留痕）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `work_order_log`;
CREATE TABLE `work_order_log` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `work_order_id` BIGINT UNSIGNED NOT NULL                COMMENT '工单ID',
  `action`        VARCHAR(30)     NOT NULL                COMMENT '动作：CREATE/START/RECTIFY/REJECT/CONFIRM/CLOSE/ESCALATE',
  `from_status`   VARCHAR(20)     DEFAULT NULL            COMMENT '原状态',
  `to_status`     VARCHAR(20)     DEFAULT NULL            COMMENT '新状态',
  `operator_id`   BIGINT UNSIGNED DEFAULT NULL            COMMENT '操作人ID（系统为空）',
  `operator_name` VARCHAR(50)     DEFAULT NULL            COMMENT '操作人名称',
  `remark`        VARCHAR(500)    DEFAULT NULL            COMMENT '操作备注',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_time` (`work_order_id`, `create_time`),
  CONSTRAINT `fk_wo_log_order` FOREIGN KEY (`work_order_id`) REFERENCES `work_order` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '工单流转日志表';

-- -------------------------------------------------------------
-- 22. AI 智能问答助手会话记录（预留：当前为 Mock Provider，后续可接大模型）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `ai_chat_message`;
CREATE TABLE `ai_chat_message` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '提问用户ID',
  `session_id`  VARCHAR(50)     NOT NULL                COMMENT '会话ID',
  `role`        VARCHAR(20)     NOT NULL                COMMENT '角色：USER/ASSISTANT/SYSTEM',
  `content`     VARCHAR(2000)   NOT NULL                COMMENT '消息内容',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_session_time` (`user_id`, `session_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 助手会话消息表';

-- -------------------------------------------------------------
-- 23. 美食积分账户表（一个用户一条记录，余额 + 累计获得/消耗）
-- balance = 可用积分；total_earned 决定等级；total_spent 为累计兑换消耗
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `user_points`;
CREATE TABLE `user_points` (
  `user_id`      BIGINT UNSIGNED NOT NULL                COMMENT '用户ID',
  `balance`      INT             NOT NULL DEFAULT 0      COMMENT '当前可用积分',
  `total_earned` INT             NOT NULL DEFAULT 0      COMMENT '累计获得积分（决定等级，扣回时同步减少）',
  `total_spent`  INT             NOT NULL DEFAULT 0      COMMENT '累计消耗积分',
  `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  KEY `idx_total_earned` (`total_earned`),
  CONSTRAINT `fk_points_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户美食积分账户表';

-- -------------------------------------------------------------
-- 24. 美食积分流水表（只追加；uk_user_biz 保证同一业务事件只记一次，实现幂等）
-- biz_type：REVIEW_APPROVED 评价通过审核 / REVIEW_LIKE 评价获赞 / REVIEW_LIKE_CANCEL 取消点赞扣回
--           REVIEW_REVOKED 评价撤回扣回 / LIKE_REVOKED 撤销点赞奖励扣回
--           REPORT_ACCEPTED 举报成立 / REDEEM 积分兑换
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `point_ledger`;
CREATE TABLE `point_ledger` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT UNSIGNED NOT NULL                COMMENT '用户ID',
  `biz_type`      VARCHAR(30)     NOT NULL                COMMENT '业务类型',
  `biz_id`        BIGINT UNSIGNED NOT NULL                COMMENT '业务ID（与 biz_type 组成幂等键）',
  `change_amount` INT             NOT NULL                COMMENT '积分变动：正为获得，负为扣减',
  `balance_after` INT             NOT NULL                COMMENT '变动后余额',
  `description`   VARCHAR(200)    DEFAULT NULL            COMMENT '流水说明',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_biz` (`user_id`, `biz_type`, `biz_id`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  KEY `idx_biz` (`biz_type`, `biz_id`),
  CONSTRAINT `fk_ledger_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '美食积分流水表';

-- -------------------------------------------------------------
-- 25. 积分兑换权益表（积分商城）
-- reward_type：COUPON 代金券 / GIFT 加菜券 / BADGE 徽章；stock = -1 表示不限量
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `point_reward`;
CREATE TABLE `point_reward` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(60)     NOT NULL                COMMENT '权益名称',
  `description` VARCHAR(200)    DEFAULT NULL            COMMENT '权益说明',
  `cost_points` INT             NOT NULL                COMMENT '所需积分',
  `reward_type` VARCHAR(20)     NOT NULL DEFAULT 'COUPON' COMMENT '类型：COUPON/GIFT/BADGE',
  `stock`       INT             NOT NULL DEFAULT -1     COMMENT '库存：-1 不限量',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1上架 0下架',
  `sort`        INT             NOT NULL DEFAULT 0      COMMENT '排序值',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分兑换权益表';

-- -------------------------------------------------------------
-- 26. 积分兑换记录表（兑换成功后生成兑换码，status：0待核销 1已核销）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `point_redemption`;
CREATE TABLE `point_redemption` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '兑换用户ID',
  `reward_id`   BIGINT UNSIGNED NOT NULL                COMMENT '权益ID',
  `reward_name` VARCHAR(60)     NOT NULL                COMMENT '兑换时的权益名称（快照）',
  `cost_points` INT             NOT NULL                COMMENT '消耗积分',
  `redeem_code` VARCHAR(32)     NOT NULL                COMMENT '兑换码',
  `status`      TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0待核销 1已核销',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `used_time`   DATETIME        DEFAULT NULL            COMMENT '核销时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_redeem_code` (`redeem_code`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  CONSTRAINT `fk_redemption_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分兑换记录表';

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================
-- 表清单速查
--  user                用户（学生/商家/管理员/食堂负责人）
--  canteen             食堂
--  stall               窗口（档口）
--  tag                 标签
--  dish                菜品
--  dish_tag            菜品-标签关联
--  review              评价
--  review_image        评价图片
--  review_like         评价点赞
--  favorite            菜品收藏
--  report              举报
--  user_taste          用户口味画像
--  recommend_log       推荐曝光/反馈埋点
--  notice              公告/轮播
--  sys_role            系统角色（RBAC + 数据权限范围）
--  sys_permission      权限点
--  sys_role_permission 角色权限关联
--  sys_audit_log       操作审计日志
--  notification        消息通知
--  work_order          食安/整改工单
--  work_order_log      工单流转日志
--  ai_chat_message     AI 助手会话消息（预留）
--  user_points         用户美食积分账户
--  point_ledger        美食积分流水（幂等键 user_id + biz_type + biz_id）
--  point_reward        积分兑换权益（积分商城）
--  point_redemption    积分兑换记录
-- =============================================================
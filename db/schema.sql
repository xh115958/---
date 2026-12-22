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
-- 角色：STUDENT 学生 / MERCHANT 商家 / ADMIN 管理员
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`    VARCHAR(50)     NOT NULL                COMMENT '学号 / 登录账号',
  `password`    VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 加密后的密码',
  `nickname`    VARCHAR(50)     NOT NULL                COMMENT '昵称',
  `avatar`      VARCHAR(255)    DEFAULT NULL            COMMENT '头像地址',
  `phone`       VARCHAR(20)     DEFAULT NULL            COMMENT '手机号',
  `role`        VARCHAR(20)     NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/MERCHANT/ADMIN',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1正常 0禁用',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role_status` (`role`, `status`)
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
-- 13. 推荐记录表（记录每次推荐的策略与理由，用于效果统计与答辩展示）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `recommend_log`;
CREATE TABLE `recommend_log` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT UNSIGNED NOT NULL             COMMENT '被推荐用户ID',
  `dish_id`    BIGINT UNSIGNED NOT NULL             COMMENT '推荐菜品ID',
  `strategy`   VARCHAR(20)     NOT NULL             COMMENT '策略：CONTENT/CF/HOT/RULE',
  `score`      DOUBLE          NOT NULL DEFAULT 0   COMMENT '推荐得分',
  `reason`     VARCHAR(200)    DEFAULT NULL         COMMENT '推荐理由（展示给用户）',
  `create_time` DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  KEY `idx_dish` (`dish_id`)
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

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================
-- 表清单速查
--  user           用户（学生/商家/管理员）
--  canteen        食堂
--  stall          窗口（档口）
--  tag            标签
--  dish           菜品
--  dish_tag       菜品-标签关联
--  review         评价
--  review_image   评价图片
--  review_like    评价点赞
--  favorite       菜品收藏
--  report         举报
--  user_taste     用户口味画像
--  recommend_log  推荐记录
--  notice         公告/轮播
-- =============================================================
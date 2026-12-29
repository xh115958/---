-- =============================================================
-- 增量升级脚本：美食积分功能（不删除任何已有数据）
-- 适用：已经按旧版 schema.sql 建好库的环境（本地已有库 / 云服务器）
-- 用法：mysql -u root -p --default-character-set=utf8mb4 campus_dish < db/upgrade-20261230-points.sql
-- 说明：新库直接执行 schema.sql + data.sql 即可，无需再跑本脚本。
--       用户积分账户由后端首次访问时自动创建，本脚本只建表 + 初始化积分商城权益。
-- =============================================================

USE `campus_dish`;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `user_points` (
  `user_id`      BIGINT UNSIGNED NOT NULL                COMMENT '用户ID',
  `balance`      INT             NOT NULL DEFAULT 0      COMMENT '当前可用积分',
  `total_earned` INT             NOT NULL DEFAULT 0      COMMENT '累计获得积分（决定等级，扣回时同步减少）',
  `total_spent`  INT             NOT NULL DEFAULT 0      COMMENT '累计消耗积分',
  `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  KEY `idx_total_earned` (`total_earned`),
  CONSTRAINT `fk_points_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户美食积分账户表';

CREATE TABLE IF NOT EXISTS `point_ledger` (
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

CREATE TABLE IF NOT EXISTS `point_reward` (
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

CREATE TABLE IF NOT EXISTS `point_redemption` (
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

-- 积分商城初始权益（重复执行不会产生重复数据）
INSERT INTO `point_reward` (`id`, `name`, `description`, `cost_points`, `reward_type`, `stock`, `status`, `sort`) VALUES
(1, '2 元早餐券',     '食堂任意窗口通用，满 5 元可用，有效期 7 天',                  30,  'COUPON', -1, 1, 1),
(2, '5 元加菜券',     '窗口单笔满 12 元加一份小菜或饮品，有效期 7 天',              80,  'GIFT',   50, 1, 2),
(3, '10 元餐饮代金券', '指定食堂通用代金券，满 20 元可用，有效期 14 天',             150, 'COUPON', 20, 1, 3),
(4, '校园美食家徽章', '永久点亮个人主页「校园美食家」徽章',                          300, 'BADGE',  -1, 1, 4)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `description` = VALUES(`description`),
  `cost_points` = VALUES(`cost_points`), `reward_type` = VALUES(`reward_type`);
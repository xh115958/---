-- =============================================================
-- 校园菜品评价与推荐系统 —— 初始化演示数据
-- 依赖：先执行 schema.sql
-- 说明：脚本末尾会根据已通过的评价重算菜品统计字段，
--       所以不要手工改 avg_score，跑一遍脚本即可保证一致。
-- =============================================================

USE `campus_dish`;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE `sys_audit_log`;
TRUNCATE TABLE `sys_role_permission`;
TRUNCATE TABLE `sys_permission`;
TRUNCATE TABLE `sys_role`;
TRUNCATE TABLE `notification`;
TRUNCATE TABLE `work_order_log`;
TRUNCATE TABLE `work_order`;
TRUNCATE TABLE `ai_chat_message`;
TRUNCATE TABLE `point_redemption`;
TRUNCATE TABLE `point_ledger`;
TRUNCATE TABLE `point_reward`;
TRUNCATE TABLE `user_points`;
TRUNCATE TABLE `review_like`;
TRUNCATE TABLE `review_image`;
TRUNCATE TABLE `review`;
TRUNCATE TABLE `favorite`;
TRUNCATE TABLE `report`;
TRUNCATE TABLE `recommend_log`;
TRUNCATE TABLE `user_taste`;
TRUNCATE TABLE `dish_tag`;
TRUNCATE TABLE `dish`;
TRUNCATE TABLE `tag`;
TRUNCATE TABLE `stall`;
TRUNCATE TABLE `canteen`;
TRUNCATE TABLE `notice`;
TRUNCATE TABLE `user`;

SET FOREIGN_KEY_CHECKS = 1;

-- -------------------------------------------------------------
-- 1. 用户
-- 密码说明：
--   admin      / admin123
--   20210101   / 123456   （学生 · 张三）
--   20210102   / 123456   （学生 · 李四）
--   20210103   / 123456   （学生 · 王五）
--   merchant01 / 123456   （商家 · 川味小炒窗口）
--   canteen01  / 123456   （食堂负责人 · 第一食堂，数据权限=CANTEEN）
-- -------------------------------------------------------------
INSERT INTO `user` (`id`, `username`, `password`, `nickname`, `phone`, `role`, `canteen_id`, `status`) VALUES
(1, 'admin',      '$2b$10$32pViaLsqtiiWWDRNH/ATORoo78R801KEOpxOuxQNCtdyUgLE3BMO', '系统管理员',   '13800000000', 'ADMIN',            NULL, 1),
(2, '20210101',   '$2b$10$TKzX7Pm2d.eN1HxC0ixpKuqmyH8PSF.y1gT5UcH.PKP6468qjr3MC', '张三',         '13800000001', 'STUDENT',          NULL, 1),
(3, '20210102',   '$2b$10$TKzX7Pm2d.eN1HxC0ixpKuqmyH8PSF.y1gT5UcH.PKP6468qjr3MC', '李四',         '13800000002', 'STUDENT',          NULL, 1),
(4, '20210103',   '$2b$10$TKzX7Pm2d.eN1HxC0ixpKuqmyH8PSF.y1gT5UcH.PKP6468qjr3MC', '王五',         '13800000003', 'STUDENT',          NULL, 1),
(5, 'merchant01', '$2b$10$TKzX7Pm2d.eN1HxC0ixpKuqmyH8PSF.y1gT5UcH.PKP6468qjr3MC', '川味小炒',     '13900000001', 'MERCHANT',         NULL, 1),
(6, 'canteen01',  '$2b$10$TKzX7Pm2d.eN1HxC0ixpKuqmyH8PSF.y1gT5UcH.PKP6468qjr3MC', '第一食堂负责人', '13900000002', 'CANTEEN_MANAGER',  1,    1);

-- -------------------------------------------------------------
-- 2. 食堂
-- -------------------------------------------------------------
INSERT INTO `canteen` (`id`, `name`, `address`, `floor`, `open_time`, `close_time`, `description`, `sort`, `status`) VALUES
(1, '第一食堂', '学生生活区东侧', 1, '06:30:00', '20:30:00', '面积最大、窗口最多，主打大众家常菜', 1, 1),
(2, '第二食堂', '学生生活区西侧', 2, '07:00:00', '21:00:00', '重口味聚集地，麻辣香锅与冒菜人气高', 2, 1),
(3, '教工餐厅', '行政楼一层', 1, '11:00:00', '19:00:00', '环境安静，菜品偏清淡，适合小炒', 3, 1);

-- -------------------------------------------------------------
-- 3. 窗口
-- -------------------------------------------------------------
INSERT INTO `stall` (`id`, `canteen_id`, `owner_id`, `name`, `description`, `status`) VALUES
(1, 1, 5,    '川味小炒', '现炒现做，川菜为主', 1),
(2, 1, NULL, '面食档',   '拉面、汤面、凉面',     1),
(3, 1, NULL, '轻食沙拉', '低卡轻食，减脂首选',   1),
(4, 2, NULL, '麻辣香锅', '自选称重，麻辣鲜香',   1),
(5, 2, NULL, '粥粉面档', '广式粥粉，全天供应',   1),
(6, 3, NULL, '家常小炒', '清淡少油，现点现炒',   1);

-- -------------------------------------------------------------
-- 4. 标签
-- -------------------------------------------------------------
INSERT INTO `tag` (`id`, `name`, `type`, `sort`, `status`) VALUES
(1, '麻辣',   'FLAVOR',   1, 1),
(2, '香辣',   'FLAVOR',   2, 1),
(3, '清淡',   'FLAVOR',   3, 1),
(4, '酸甜',   'FLAVOR',   4, 1),
(5, '减脂',   'DIET',     1, 1),
(6, '高蛋白', 'DIET',     2, 1),
(7, '素食',   'DIET',     3, 1),
(8, '低油',   'DIET',     4, 1),
(9, '主食',   'CATEGORY', 1, 1),
(10, '荤菜',  'CATEGORY', 2, 1),
(11, '素菜',  'CATEGORY', 3, 1),
(12, '汤品',  'CATEGORY', 4, 1),
(13, '饮品',  'CATEGORY', 5, 1),
(14, '小吃',  'CATEGORY', 6, 1);

-- -------------------------------------------------------------
-- 5. 菜品（评分字段先置 0，脚本末尾统一重算）
-- -------------------------------------------------------------
INSERT INTO `dish` (`id`, `stall_id`, `canteen_id`, `name`, `price`, `description`, `category`, `spicy_level`, `status`) VALUES
(1,  1, 1, '宫保鸡丁',     12.00, '鸡腿肉配油炸花生，甜辣口，下饭神器',        '荤菜', 2, 1),
(2,  1, 1, '麻婆豆腐',      8.00, '嫩豆腐配牛肉末，麻辣鲜香',                  '素菜', 2, 1),
(3,  1, 1, '水煮肉片',     15.00, '里脊肉片，红油汤底，配豆芽',                '荤菜', 3, 1),
(4,  1, 1, '鱼香肉丝',     12.00, '酸甜微辣，配木耳与笋丝',                    '荤菜', 1, 1),
(5,  2, 1, '番茄牛腩面',   14.00, '牛腩炖足两小时，番茄汤底浓郁',              '主食', 0, 1),
(6,  2, 1, '牛肉拉面',     13.00, '手工拉面，清汤配卤牛肉',                    '主食', 0, 1),
(7,  2, 1, '酸辣粉',        9.00, '红薯粉条，酸辣开胃',                        '主食', 2, 1),
(8,  2, 1, '鸡丝凉面',     10.00, '夏日限定，麻酱味浓',                        '主食', 0, 1),
(9,  3, 1, '鸡胸肉沙拉',   16.00, '低温慢煮鸡胸，配油醋汁，约 320 大卡',        '素菜', 0, 1),
(10, 3, 1, '藜麦糙米饭',   12.00, '藜麦搭配糙米与烤时蔬',                      '主食', 0, 1),
(11, 4, 2, '麻辣香锅',     18.00, '自选食材称重，默认中辣',                    '荤菜', 3, 1),
(12, 4, 2, '干锅花菜',     12.00, '花菜配五花肉，干香入味',                    '素菜', 2, 1),
(13, 4, 2, '冒菜',         16.00, '一人食小火锅，汤底可选',                    '荤菜', 2, 1),
(14, 5, 2, '皮蛋瘦肉粥',    6.00, '熬煮三小时，配咸鸭蛋',                      '汤品', 0, 1),
(15, 5, 2, '鲜虾云吞面',   15.00, '手工云吞，整只鲜虾',                        '主食', 0, 1),
(16, 5, 2, '猪脚饭',       14.00, '卤猪脚配酸菜，分量足',                      '主食', 0, 1),
(17, 6, 3, '清蒸鲈鱼',     22.00, '当日鲜鱼，少油清蒸',                        '荤菜', 0, 1),
(18, 6, 3, '蒜蓉西兰花',    9.00, '大火快炒，保留脆度',                        '素菜', 0, 1),
(19, 6, 3, '冬瓜排骨汤',    9.00, '清淡解腻，炖足一小时',                      '汤品', 0, 1),
(20, 6, 3, '现磨豆浆',      3.00, '无糖现磨，早餐供应',                        '饮品', 0, 1);

-- -------------------------------------------------------------
-- 6. 菜品标签关联
-- -------------------------------------------------------------
INSERT INTO `dish_tag` (`dish_id`, `tag_id`) VALUES
(1, 2), (1, 10),
(2, 1), (2, 11), (2, 7),
(3, 1), (3, 10),
(4, 4), (4, 10),
(5, 9), (5, 6),
(6, 9), (6, 3),
(7, 4), (7, 9),
(8, 9), (8, 3),
(9, 5), (9, 6), (9, 8),
(10, 5), (10, 9), (10, 8),
(11, 1), (11, 10),
(12, 2), (12, 11),
(13, 1), (13, 10),
(14, 3), (14, 12),
(15, 9), (15, 3),
(16, 9), (16, 10),
(17, 3), (17, 10), (17, 6), (17, 8),
(18, 3), (18, 11), (18, 8),
(19, 12), (19, 3),
(20, 13), (20, 3);

-- -------------------------------------------------------------
-- 7. 评价（status=1 表示审核通过）
-- -------------------------------------------------------------
INSERT INTO `review` (`id`, `user_id`, `dish_id`, `score_taste`, `score_price`, `score_hygiene`, `score_overall`, `content`, `is_anonymous`, `like_count`, `status`) VALUES
(1,  2,  1, 5, 5, 4, 4.80, '宫保鸡丁分量很足，花生是现炸的，脆。', 0, 6, 1),
(2,  3,  1, 4, 5, 4, 4.30, '味道不错，就是有点偏甜。',             0, 2, 1),
(3,  4,  1, 5, 4, 5, 4.70, '窗口阿姨手脚很快，不用排太久。',       1, 1, 1),
(4,  2,  2, 4, 5, 4, 4.30, '八块钱一大份，豆腐很嫩。',             0, 4, 1),
(5,  3,  2, 5, 5, 5, 5.00, '麻味够，牛肉末给得不抠。',             0, 8, 1),
(6,  2,  3, 4, 4, 4, 4.00, '辣度偏高，能吃辣的可以试。',           0, 3, 1),
(7,  4,  3, 3, 4, 4, 3.60, '肉片有点少，油偏多。',                 0, 0, 1),
(8,  3,  4, 5, 4, 4, 4.50, '酸甜口很正，配米饭刚好。',             0, 2, 1),
(9,  2,  5, 5, 4, 5, 4.80, '牛腩炖得很烂，汤能喝干净。',           0, 9, 1),
(10, 3,  5, 4, 4, 5, 4.30, '稍微有点咸，但料足。',                 0, 1, 1),
(11, 4,  6, 4, 5, 4, 4.30, '十三块一大碗，性价比很高。',           0, 5, 1),
(12, 2,  7, 5, 5, 4, 4.80, '酸辣粉是真的够味，粉条 Q 弹。',         0, 7, 1),
(13, 3,  8, 4, 4, 4, 4.00, '麻酱有点稠，天热吃还行。',             0, 0, 1),
(14, 2,  9, 3, 3, 5, 3.60, '食材新鲜，但 16 块一份确实贵。',       0, 2, 1),
(15, 4,  9, 4, 2, 5, 3.70, '减脂期吃还行，性价比一般。',           1, 1, 1),
(16, 3, 10, 4, 4, 5, 4.30, '糙米煮得不错，不难嚼。',               0, 1, 1),
(17, 2, 11, 5, 4, 4, 4.50, '香锅料很足，两个人吃刚好。',           0, 11, 1),
(18, 4, 11, 4, 3, 4, 3.80, '按重量算下来有点贵，人均三十多。',     0, 3, 1),
(19, 3, 12, 5, 5, 4, 4.80, '干锅花菜火候到位，很下饭。',           0, 4, 1),
(20, 2, 13, 4, 4, 4, 4.00, '冒菜汤底可以选，微辣也够味。',         0, 2, 1),
(21, 4, 14, 4, 5, 5, 4.50, '六块钱一碗，早餐首选。',               0, 3, 1),
(22, 2, 15, 5, 4, 5, 4.80, '云吞里真的有整只虾。',                 0, 6, 1),
(23, 3, 16, 4, 5, 4, 4.30, '猪脚炖得软烂，酸菜解腻。',             0, 2, 1),
(24, 2, 17, 5, 3, 5, 4.40, '鱼很新鲜，就是 22 一份偏贵。',         0, 3, 1),
(25, 4, 18, 4, 4, 5, 4.30, '炒得脆，油不多。',                     0, 1, 1),
(26, 3, 19, 4, 4, 5, 4.30, '清爽，夏天喝很舒服。',                 0, 1, 1),
(27, 2, 20, 4, 5, 5, 4.50, '无糖现磨，比外面的豆浆浓。',           0, 2, 1);

-- 一条待审核的评价，用于演示审核流程
INSERT INTO `review` (`id`, `user_id`, `dish_id`, `score_taste`, `score_price`, `score_hygiene`, `score_overall`, `content`, `is_anonymous`, `like_count`, `status`) VALUES
(28, 4, 5, 1, 1, 1, 1.00, '这家店太难吃了，别去', 1, 0, 0);

-- -------------------------------------------------------------
-- 8. 收藏与点赞（用于验证统计逻辑）
-- -------------------------------------------------------------
INSERT INTO `favorite` (`user_id`, `dish_id`) VALUES
(2, 1), (2, 5), (2, 11), (3, 2), (3, 9), (4, 3), (4, 15);

INSERT INTO `review_like` (`review_id`, `user_id`) VALUES
(1, 3), (1, 4), (5, 2), (5, 4), (12, 3), (17, 3), (22, 4);

-- -------------------------------------------------------------
-- 9. 用户口味画像（演示数据，后续由评价行为自动更新）
-- -------------------------------------------------------------
INSERT INTO `user_taste` (`user_id`, `spicy_pref`, `price_min`, `price_max`, `prefer_tags`, `avg_score_given`, `review_count`) VALUES
(2, 2, 10.00, 20.00, '1,2,10', 4.20, 9),
(3, 3, 8.00,  18.00, '1,9,10',  4.30, 9),
(4, 1, 6.00,  16.00, '3,5,8',   4.10, 9);

-- -------------------------------------------------------------
-- 10. 推荐记录（演示“猜你喜欢”接口的返回结构）
-- -------------------------------------------------------------
INSERT INTO `recommend_log` (`user_id`, `dish_id`, `strategy`, `score`, `reason`, `clicked`, `clicked_time`, `create_time`) VALUES
(2, 5,  'CF',      0.92, '和你口味相似的同学都在点',       1, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 11, 'CONTENT', 0.88, '你常给麻辣口味的菜品打高分',     0, NULL, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2, 15, 'HOT',     0.85, '本周第二食堂热销第三',             1, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(3, 2,  'CF',      0.90, '相似用户好评率 96%',               1, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 7,  'CONTENT', 0.86, '你偏好酸辣口味',                   0, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 9,  'RULE',    0.80, '符合你的减脂与价格偏好',           0, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 1,  'CONTENT', 0.81, '你常给川菜打高分',                 1, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 11, 'HOT',     0.84, '本周人气飙升',                     1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 14, 'HOT',     0.79, '早餐时段热门',                     0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 12, 'CONTENT', 0.83, '偏好香辣口味',                     0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 15, 'RULE',    0.82, '价格与口味匹配',                   1, NOW(), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(4, 11, 'CF',      0.87, '和你口味相似的同学都在点',         0, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 5,  'FEEDBACK', 1.0, 'feedback:CLICK:CF',                0, NULL, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2, 15, 'FEEDBACK', 1.0, 'feedback:CLICK:HOT',               0, NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 2,  'FEEDBACK', 1.0, 'feedback:CLICK:CF',                0, NULL, DATE_SUB(NOW(), INTERVAL 3 DAY));

-- -------------------------------------------------------------
-- 11. 公告与轮播
-- -------------------------------------------------------------
INSERT INTO `notice` (`title`, `content`, `type`, `sort`, `status`) VALUES
('本周新菜上线', '第二食堂新增三道秋季限定菜品，欢迎试吃评价。', 'NOTICE', 1, 1),
('评价有礼',     '本周发布图文评价即可参与食堂代金券抽奖。',     'NOTICE', 2, 1),
('第一食堂',     '窗口最多，家常菜首选',                         'BANNER', 1, 1),
('第二食堂',     '麻辣香锅与冒菜人气王',                         'BANNER', 2, 1),
('教工餐厅',     '清淡小炒，环境安静',                           'BANNER', 3, 1);

-- =============================================================
-- 12. 重算菜品统计字段（评价增删改、审核通过后都应执行同类逻辑）
-- =============================================================
UPDATE `dish` d
SET
  d.review_count = (
    SELECT COUNT(*) FROM `review` r WHERE r.dish_id = d.id AND r.status = 1
  ),
  d.score_taste = (
    SELECT IFNULL(ROUND(AVG(r.score_taste), 2), 0) FROM `review` r WHERE r.dish_id = d.id AND r.status = 1
  ),
  d.score_price = (
    SELECT IFNULL(ROUND(AVG(r.score_price), 2), 0) FROM `review` r WHERE r.dish_id = d.id AND r.status = 1
  ),
  d.score_hygiene = (
    SELECT IFNULL(ROUND(AVG(r.score_hygiene), 2), 0) FROM `review` r WHERE r.dish_id = d.id AND r.status = 1
  ),
  d.avg_score = (
    SELECT IFNULL(ROUND(AVG(r.score_overall), 2), 0) FROM `review` r WHERE r.dish_id = d.id AND r.status = 1
  );

UPDATE `dish` d
SET d.favorite_count = (SELECT COUNT(*) FROM `favorite` f WHERE f.dish_id = d.id);

-- 校验：查看重算结果
SELECT d.id, d.name, d.avg_score, d.review_count, d.favorite_count
FROM `dish` d
ORDER BY d.avg_score DESC;

-- =============================================================
-- 13. RBAC 角色、权限点与授权（2026-12 企业级能力补齐）
-- =============================================================
INSERT INTO `sys_role` (`id`, `code`, `name`, `description`, `data_scope`, `builtin`, `status`) VALUES
(1, 'ADMIN',           '系统管理员',   '拥有全部权限，数据范围=全部',                 'ALL',     1, 1),
(2, 'MERCHANT',        '商家',         '管理自有窗口与菜品，处理本窗口整改工单',       'STALL',   1, 1),
(3, 'CANTEEN_MANAGER', '食堂负责人',   '仅能查看/管理所属食堂的工单与数据（按 canteen_id 过滤）', 'CANTEEN', 1, 1),
(4, 'STUDENT',         '学生',         '浏览评价、收藏与使用 AI 助手，数据仅限本人',   'SELF',    1, 1);

INSERT INTO `sys_permission` (`id`, `code`, `name`, `module`, `description`, `sort`) VALUES
(1,  'dashboard:view',      '查看数据看板',   '数据统计', '管理端数据总览',                       1),
(2,  'review:audit',        '审核评价',       '内容治理', '通过/拒绝待审核评价',                  2),
(3,  'user:manage',         '用户管理',       '系统管理', '启禁用账号、重置密码',                 3),
(4,  'dish:manage',         '管理菜品',       '内容管理', '上下架/编辑菜品',                      4),
(5,  'notice:manage',       '管理公告',       '内容管理', '发布/下线公告与轮播',                  5),
(6,  'workorder:view',      '查看整改工单',   '食安治理', '按数据权限查看工单与流转日志',         6),
(7,  'workorder:handle',    '处理整改工单',   '食安治理', '开始处理、提交整改',                   7),
(8,  'workorder:manage',    '管理整改工单',   '食安治理', '派单、验收、驳回、关闭工单',           8),
(9,  'rbac:manage',         '角色权限管理',   '系统管理', '查看与配置角色权限矩阵',               9),
(10, 'auditlog:view',       '查看审计日志',   '系统管理', '查询写操作审计日志',                   10),
(11, 'recommend:analytics', '推荐效果评估',   '数据统计', '查看推荐曝光/点击/CTR 看板',           11),
(12, 'ai:chat',             '使用 AI 助手',   '智能助手', '使用智能问答助手（预留）',             12),
(13, 'notification:view',   '消息通知',       '消息中心', '查看个人通知',                         13),
(14, 'merchant:console',    '商家工作台',     '商家中心', '进入商家后台',                         14),
(15, 'canteen:manage',      '食堂数据管理',   '食安治理', '按所属食堂管理数据',                   15);

-- ADMIN：全部权限
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),(1,9),(1,10),(1,11),(1,12),(1,13),(1,14),(1,15);
-- MERCHANT：商家工作台 + 工单查看/处理 + 通知 + AI
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(2,6),(2,7),(2,12),(2,13),(2,14);
-- CANTEEN_MANAGER：看板 + 工单全流程 + 通知 + AI
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(3,1),(3,6),(3,7),(3,8),(3,12),(3,13),(3,15);
-- STUDENT：AI 助手 + 通知
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(4,12),(4,13);

-- =============================================================
-- 14. 通知中心演示数据
-- =============================================================
INSERT INTO `notification` (`user_id`, `type`, `title`, `content`, `biz_type`, `biz_id`, `link`, `is_read`, `create_time`) VALUES
(1, 'SYSTEM',       '欢迎使用校园菜品评价与推荐系统', 'RBAC、审计日志、整改工单与推荐评估看板已上线。', 'SYSTEM', NULL, '/admin/dashboard', 0, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 'REVIEW_AUDIT', '你的评价已通过审核',             '宫保鸡丁的评价已通过审核并计入菜品评分。',     'REVIEW', 1,    '/me',              0, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(2, 'MERCHANT_REPLY','商家回复了你的评价',            '川味小炒回复了你对宫保鸡丁的评价。',           'REVIEW', 1,    '/dish/1',          1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 'WORK_ORDER',   '你有一个新的整改工单待处理',     '第一食堂 · 川味小炒：后厨卫生整改，请尽快处理。', 'WORK_ORDER', 1, '/merchant/workorders', 0, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(6, 'WORK_ORDER',   '第一食堂有工单已超时升级',       '工单 WO-DEMO-0001 已超过整改时限，请跟进处理。', 'WORK_ORDER', 1, '/manager/workorders',  0, DATE_SUB(NOW(), INTERVAL 1 HOUR));

-- =============================================================
-- 15. 食安/整改工单演示数据（覆盖超时升级与不同状态）
-- =============================================================
INSERT INTO `work_order`
(`id`, `order_no`, `title`, `type`, `source`, `source_id`, `canteen_id`, `stall_id`, `dish_id`, `description`, `severity`, `status`, `handler_id`, `deadline`, `measure`, `escalate_level`, `escalated`, `created_by`, `create_time`, `handled_at`) VALUES
(1, 'WO-DEMO-0001', '川味小炒后厨卫生整改', 'HYGIENE', 'REVIEW', 7, 1, 1, 3,
 '评价反馈“肉片有点少，油偏多”，且卫生评分偏低，请核查后厨操作规范与用油情况。',
 'HIGH', 'PENDING', NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR), NULL, 1, 1, 1, DATE_SUB(NOW(), INTERVAL 14 HOUR), NULL),
(2, 'WO-DEMO-0002', '麻辣香锅档口异物投诉核查', 'FOOD_SAFETY', 'MANUAL', NULL, 2, 4, 11,
 '学生反映麻辣香锅中发现头发，要求档口立即自查食材遮盖与佩戴工作帽情况。',
 'CRITICAL', 'PROCESSING', 1, DATE_ADD(NOW(), INTERVAL 10 HOUR),
 '已要求档口停业自查 2 小时，重新整理食材并补齐防尘罩。', 0, 0, 1, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(3, 'WO-DEMO-0003', '面食档出餐效率整改', 'SERVICE', 'MANUAL', NULL, 1, 2, 5,
 '午餐高峰排队超过 15 分钟，要求优化备餐与叫号流程。',
 'MEDIUM', 'RECTIFIED', 1, DATE_ADD(NOW(), INTERVAL 20 HOUR),
 '增加高峰时段 2 名帮工，预制备餐并启用取餐叫号。', 0, 0, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR));

INSERT INTO `work_order_log` (`work_order_id`, `action`, `from_status`, `to_status`, `operator_id`, `operator_name`, `remark`, `create_time`) VALUES
(1, 'CREATE',   NULL,          'PENDING',    1, '系统',           '关联评价 #7 自动生成工单', DATE_SUB(NOW(), INTERVAL 14 HOUR)),
(1, 'ESCALATE', 'PENDING',     'PENDING',    NULL, '系统定时任务', '超过整改时限，自动升级（第 1 次）并通知管理员与食堂负责人', DATE_SUB(NOW(), INTERVAL 1 HOUR)),
(2, 'CREATE',   NULL,          'PENDING',    1, '系统管理员',     '人工创建工单',             DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(2, 'START',    'PENDING',     'PROCESSING', 1, '系统管理员',     '已联系档口负责人现场核查', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(3, 'CREATE',   NULL,          'PENDING',    1, '系统管理员',     '人工创建工单',             DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 'START',    'PENDING',     'PROCESSING', 1, '系统管理员',     '开始整改',                 DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(3, 'RECTIFY',  'PROCESSING',  'RECTIFIED',  1, '系统管理员',     '提交整改措施待验收',       DATE_SUB(NOW(), INTERVAL 18 HOUR));

-- =============================================================
-- 16. 美食积分演示数据
-- 规则：评价通过审核 +10（带图 +5）；评价获赞 +2/个（每日上限 20，取消点赞扣回）；
--       举报成立 +20；评价被删除/隐藏/驳回扣回对应奖励；积分可在积分商城兑换权益。
-- 说明：流水 uk_user_biz(user_id, biz_type, biz_id) 与上面 review / review_like 的演示数据对应：
--       review_like 自增 ID 依次为 1:(1,3) 2:(1,4) 3:(5,2) 4:(5,4) 5:(12,3) 6:(17,3) 7:(22,4)
-- =============================================================
INSERT INTO `point_reward` (`id`, `name`, `description`, `cost_points`, `reward_type`, `stock`, `status`, `sort`) VALUES
(1, '2 元早餐券',     '食堂任意窗口通用，满 5 元可用，有效期 7 天',                  30,  'COUPON', -1, 1, 1),
(2, '5 元加菜券',     '窗口单笔满 12 元加一份小菜或饮品，有效期 7 天',              80,  'GIFT',   50, 1, 2),
(3, '10 元餐饮代金券', '指定食堂通用代金券，满 20 元可用，有效期 14 天',             150, 'COUPON', 20, 1, 3),
(4, '校园美食家徽章', '永久点亮个人主页「校园美食家」徽章',                          300, 'BADGE',  -1, 1, 4);

-- 账户：张三（user 2）累计获得 40、兑换消耗 30、余额 10；李四（user 3）累计 34、余额 34
INSERT INTO `user_points` (`user_id`, `balance`, `total_earned`, `total_spent`) VALUES
(1, 0, 0, 0), (2, 10, 40, 30), (3, 34, 34, 0), (4, 0, 0, 0), (5, 0, 0, 0), (6, 0, 0, 0);

INSERT INTO `point_ledger` (`user_id`, `biz_type`, `biz_id`, `change_amount`, `balance_after`, `description`, `create_time`) VALUES
(2, 'REVIEW_APPROVED', 1, 10,  10, '评价通过审核奖励', DATE_SUB(NOW(), INTERVAL 9 DAY)),
(2, 'REVIEW_APPROVED', 4, 10,  20, '评价通过审核奖励', DATE_SUB(NOW(), INTERVAL 8 DAY)),
(2, 'REVIEW_APPROVED', 9, 10,  30, '评价通过审核奖励', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(2, 'REVIEW_LIKE',     1, 2,   32, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2, 'REVIEW_LIKE',     2, 2,   34, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 'REVIEW_LIKE',     5, 2,   36, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2, 'REVIEW_LIKE',     6, 2,   38, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 'REVIEW_LIKE',     7, 2,   40, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 'REDEEM',          1, -30, 10, '兑换「2 元早餐券」', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 'REVIEW_APPROVED', 2, 10,  10, '评价通过审核奖励', DATE_SUB(NOW(), INTERVAL 9 DAY)),
(3, 'REVIEW_APPROVED', 5, 10,  20, '评价通过审核奖励', DATE_SUB(NOW(), INTERVAL 8 DAY)),
(3, 'REVIEW_APPROVED', 8, 10,  30, '评价通过审核奖励', DATE_SUB(NOW(), INTERVAL 7 DAY)),
(3, 'REVIEW_LIKE',     3, 2,   32, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(3, 'REVIEW_LIKE',     4, 2,   34, '评价获得点赞奖励', DATE_SUB(NOW(), INTERVAL 5 DAY));

INSERT INTO `point_redemption` (`id`, `user_id`, `reward_id`, `reward_name`, `cost_points`, `redeem_code`, `status`, `create_time`) VALUES
(1, 2, 1, '2 元早餐券', 30, 'SG7K2M9QX4AB', 0, DATE_SUB(NOW(), INTERVAL 1 DAY));
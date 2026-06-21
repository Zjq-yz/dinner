-- 校园外卖配送系统数据库初始化脚本
CREATE DATABASE IF NOT EXISTS campus_delivery DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campus_delivery;

-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `openid` VARCHAR(64) NOT NULL UNIQUE COMMENT '微信openid',
    `nickname` VARCHAR(64) COMMENT '昵称',
    `phone` VARCHAR(20) COMMENT '手机号',
    `avatar` VARCHAR(255) COMMENT '头像',
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: USER/ADMIN/RIDER',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 收货地址表
CREATE TABLE IF NOT EXISTS `address` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `contact_name` VARCHAR(32) NOT NULL COMMENT '联系人',
    `contact_phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `province` VARCHAR(32) COMMENT '省',
    `city` VARCHAR(32) COMMENT '市',
    `district` VARCHAR(32) COMMENT '区',
    `detail` VARCHAR(255) NOT NULL COMMENT '详细地址',
    `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认: 0否 1是',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货地址表';

-- 商家表
CREATE TABLE IF NOT EXISTS `merchant` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(64) NOT NULL COMMENT '商家名称',
    `logo` VARCHAR(255) COMMENT 'LOGO',
    `phone` VARCHAR(20) COMMENT '联系电话',
    `description` VARCHAR(500) COMMENT '商家描述',
    `opening_time` VARCHAR(10) COMMENT '营业开始时间',
    `closing_time` VARCHAR(10) COMMENT '营业结束时间',
    `min_delivery` DECIMAL(10,2) DEFAULT 0 COMMENT '起送价',
    `delivery_fee` DECIMAL(10,2) DEFAULT 0 COMMENT '配送费',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0停用 1营业',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家表';

-- 菜品分类表
CREATE TABLE IF NOT EXISTS `category` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id` BIGINT NOT NULL COMMENT '商家ID',
    `name` VARCHAR(32) NOT NULL COMMENT '分类名称',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_merchant_id` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品分类表';

-- 菜品表
CREATE TABLE IF NOT EXISTS `dish` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id` BIGINT NOT NULL COMMENT '商家ID',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `name` VARCHAR(64) NOT NULL COMMENT '菜品名称',
    `image` VARCHAR(255) COMMENT '图片',
    `description` VARCHAR(500) COMMENT '描述',
    `price` DECIMAL(10,2) NOT NULL COMMENT '价格',
    `stock` INT DEFAULT 0 COMMENT '库存',
    `sales` INT DEFAULT 0 COMMENT '销量',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0下架 1上架',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_category_id` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品表';

-- 配送区域表
CREATE TABLE IF NOT EXISTS `delivery_area` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `merchant_id` BIGINT NOT NULL COMMENT '商家ID',
    `area_name` VARCHAR(64) NOT NULL COMMENT '区域名称',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0不可用 1可用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_merchant_id` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送区域表';

-- 购物车表
CREATE TABLE IF NOT EXISTS `cart` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL UNIQUE COMMENT '用户ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- 购物车明细表
CREATE TABLE IF NOT EXISTS `cart_item` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `cart_id` BIGINT NOT NULL COMMENT '购物车ID',
    `dish_id` BIGINT NOT NULL COMMENT '菜品ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_cart_id` (`cart_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车明细表';

-- 订单表
CREATE TABLE IF NOT EXISTS `order_info` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_no` VARCHAR(32) NOT NULL UNIQUE COMMENT '订单号',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商家ID',
    `address_id` BIGINT COMMENT '收货地址ID',
    `rider_id` BIGINT COMMENT '骑手ID',
    `total_amount` DECIMAL(10,2) NOT NULL COMMENT '订单总金额',
    `delivery_fee` DECIMAL(10,2) DEFAULT 0 COMMENT '配送费',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING(待付款)/PAID(已付款)/PREPARING(制作中)/DELIVERING(配送中)/COMPLETED(已完成)/CANCELLED(已取消)',
    `remark` VARCHAR(255) COMMENT '备注',
    `pay_time` DATETIME COMMENT '付款时间',
    `deliver_time` DATETIME COMMENT '配送时间',
    `complete_time` DATETIME COMMENT '完成时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 订单明细表
CREATE TABLE IF NOT EXISTS `order_item` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `dish_id` BIGINT NOT NULL COMMENT '菜品ID',
    `dish_name` VARCHAR(64) COMMENT '菜品名称',
    `dish_image` VARCHAR(255) COMMENT '菜品图片',
    `price` DECIMAL(10,2) NOT NULL COMMENT '单价',
    `quantity` INT NOT NULL COMMENT '数量',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 骑手表
CREATE TABLE IF NOT EXISTS `rider` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL UNIQUE COMMENT '关联用户ID',
    `real_name` VARCHAR(32) NOT NULL COMMENT '真实姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '手机号',
    `status` VARCHAR(20) NOT NULL DEFAULT 'IDLE' COMMENT 'IDLE(空闲)/BUSY(忙碌)/OFFLINE(离线)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='骑手表';

-- 评价表
CREATE TABLE IF NOT EXISTS `review` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商家ID',
    `rating` INT NOT NULL COMMENT '评分: 1-5',
    `content` VARCHAR(500) COMMENT '评价内容',
    `reply` VARCHAR(500) COMMENT '商家回复',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- 聊天记录表
CREATE TABLE IF NOT EXISTS `chat_message` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `content` TEXT NOT NULL COMMENT '用户消息',
    `reply` TEXT NOT NULL COMMENT 'AI回复',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天记录表';

-- =============================================
-- 测试数据
-- =============================================

-- 商家
INSERT INTO `merchant` (`name`, `phone`, `description`, `opening_time`, `closing_time`, `min_delivery`, `delivery_fee`, `status`) VALUES
('校园炸鸡店', '13800001111', '正宗韩式炸鸡，外酥里嫩，多种口味可选', '09:00', '21:00', 15.00, 3.00, 1),
('老王麻辣烫', '13800002222', '秘制汤底，自选菜品，麻麻辣辣好过瘾', '10:00', '22:00', 12.00, 2.00, 1),
('幸福奶茶屋', '13800003333', '新鲜现做，手工茶饮，甜蜜一整天', '08:00', '20:00', 10.00, 2.00, 1),
('阿强煲仔饭', '13800004444', '广式煲仔饭，锅巴香脆，用料十足', '10:30', '20:30', 18.00, 3.00, 1),
('兰州拉面馆', '13800005555', '手工拉面，汤清味浓，正宗西北风味', '07:00', '21:00', 10.00, 2.00, 1),
('好再来水果捞', '13800006666', '新鲜水果，现切现做，健康美味', '09:00', '19:00', 8.00, 1.00, 1);

-- 分类 (merchant 1=炸鸡店)
INSERT INTO `category` (`merchant_id`, `name`, `sort_order`) VALUES
(1, '人气套餐', 1), (1, '单品炸鸡', 2), (1, '小吃饮品', 3),
(2, '荤菜区', 1), (2, '素菜区', 2), (2, '主食', 3),
(3, '招牌奶茶', 1), (3, '果茶系列', 2), (3, '咖啡系列', 3),
(4, '经典煲仔', 1), (4, '双拼煲仔', 2), (4, '小食', 3),
(5, '拉面', 1), (5, '盖浇饭', 2), (5, '凉菜', 3),
(6, '水果拼盘', 1), (6, '鲜榨果汁', 2), (6, '酸奶捞', 3);

-- 菜品 (merchant 1=炸鸡店)
INSERT INTO `dish` (`merchant_id`, `category_id`, `name`, `price`, `stock`, `sales`, `status`, `description`) VALUES
-- 炸鸡店
(1, 1, '单人炸鸡套餐', 22.00, 50, 320, 1, '鸡腿+鸡翅+薯条+可乐'),
(1, 1, '双人炸鸡套餐', 39.90, 30, 215, 1, '鸡腿x2+鸡翅x2+薯条+可乐x2'),
(1, 1, '全家桶', 59.90, 20, 98, 1, '整鸡+鸡翅+鸡米花+薯条+可乐x3'),
(1, 2, '香辣鸡腿', 9.90, 100, 520, 1, '酥脆外皮，鲜嫩多汁'),
(1, 2, '奥尔良烤翅', 12.00, 80, 430, 1, '香甜奥尔良风味，4只装'),
(1, 2, '鸡米花', 8.00, 60, 280, 1, '一口一个，香脆可口'),
(1, 3, '薯条', 6.00, 100, 350, 1, '金黄酥脆大薯条'),
(1, 3, '冰可乐', 4.00, 200, 600, 1, '冰爽畅快'),
-- 麻辣烫
(2, 4, '肥牛卷', 8.00, 60, 400, 1, '鲜嫩肥牛卷100g'),
(2, 4, '午餐肉', 5.00, 80, 300, 1, '经典午餐肉片'),
(2, 4, '虾滑', 10.00, 40, 250, 1, '手打虾滑100g'),
(2, 5, '娃娃菜', 3.00, 100, 500, 1, '新鲜娃娃菜'),
(2, 5, '金针菇', 2.50, 120, 450, 1, '菌菇之王'),
(2, 5, '土豆片', 2.00, 100, 380, 1, '爽脆土豆片'),
(2, 6, '方便面', 2.00, 200, 600, 1, '经典主食'),
(2, 6, '米饭', 1.50, 300, 400, 1, '优质大米'),
-- 奶茶店
(3, 7, '经典珍珠奶茶', 12.00, 100, 800, 1, 'Q弹珍珠+浓郁奶茶'),
(3, 7, '抹茶奶盖', 16.00, 60, 450, 1, '日式抹茶+芝士奶盖'),
(3, 7, '芋泥波波奶茶', 15.00, 50, 380, 1, '绵密芋泥+黑糖波波'),
(3, 8, '百香果双响炮', 14.00, 80, 500, 1, '酸甜百香果+椰果+珍珠'),
(3, 8, '柠檬绿茶', 10.00, 100, 420, 1, '清爽柠檬+茉莉绿茶'),
(3, 9, '美式咖啡', 15.00, 60, 200, 1, '经典美式，提神醒脑'),
(3, 9, '拿铁咖啡', 17.00, 50, 180, 1, '丝滑拿铁'),
-- 煲仔饭
(4, 10, '腊味煲仔饭', 22.00, 40, 280, 1, '广式腊肠腊肉，经典之选'),
(4, 10, '滑鸡煲仔饭', 20.00, 35, 220, 1, '嫩滑鸡肉，香菇提鲜'),
(4, 10, '排骨煲仔饭', 24.00, 30, 190, 1, '秘制排骨，豉香浓郁'),
(4, 11, '腊味滑鸡双拼', 25.00, 25, 150, 1, '双倍满足'),
(4, 12, '煎蛋', 2.00, 100, 300, 1, '加个蛋更香'),
(4, 12, '例汤', 3.00, 80, 200, 1, '每日例汤'),
-- 拉面馆
(5, 13, '牛肉拉面', 15.00, 80, 600, 1, '牛肉片+手工拉面'),
(5, 13, '鸡蛋拉面', 12.00, 80, 450, 1, '煎蛋+手工拉面'),
(5, 13, '酸菜牛肉面', 17.00, 60, 380, 1, '酸菜+牛肉，开胃之选'),
(5, 14, '土豆烧肉饭', 16.00, 50, 320, 1, '土豆炖肉+米饭'),
(5, 14, '鱼香肉丝饭', 18.00, 40, 280, 1, '经典鱼香肉丝盖饭'),
(5, 15, '凉拌黄瓜', 5.00, 60, 200, 1, '清爽开胃'),
(5, 15, '皮蛋豆腐', 6.00, 50, 180, 1, '经典凉菜'),
-- 水果捞
(6, 16, '缤纷水果拼盘', 18.00, 40, 350, 1, '当季新鲜水果拼盘'),
(6, 16, '芒果双拼', 22.00, 30, 280, 1, '芒果+火龙果'),
(6, 17, '西瓜汁', 10.00, 80, 450, 1, '鲜榨西瓜汁'),
(6, 17, '橙汁', 12.00, 60, 380, 1, '鲜榨橙汁'),
(6, 18, '经典酸奶捞', 16.00, 50, 300, 1, '酸奶+水果+坚果'),
(6, 18, '草莓酸奶捞', 19.00, 30, 220, 1, '草莓+酸奶+麦片');

-- 配送区域
INSERT INTO `delivery_area` (`merchant_id`, `area_name`, `status`) VALUES
(1, '东校区', 1), (1, '西校区', 1), (1, '南校区', 1),
(2, '东校区', 1), (2, '西校区', 1),
(3, '全校', 1),
(4, '东校区', 1), (4, '南校区', 1),
(5, '东校区', 1), (5, '西校区', 1), (5, '南校区', 1),
(6, '全校', 1);

-- =============================================
-- 用户数据
-- =============================================
INSERT INTO `user` (`id`, `openid`, `nickname`, `phone`, `avatar`, `role`, `status`) VALUES
(1, 'test_openid_001', '张三同学', '13800000001', '', 'USER', 1),
(2, 'test_openid_002', '李四同学', '13800000002', '', 'USER', 1),
(3, 'test_openid_003', '王五骑手', '13800000003', '', 'RIDER', 1),
(4, 'test_openid_004', '赵六管理员', '13800000004', '', 'ADMIN', 1),
(5, 'test_openid_005', '小明同学', '13800000005', '', 'USER', 1);

-- 收货地址
INSERT INTO `address` (`user_id`, `contact_name`, `contact_phone`, `province`, `city`, `district`, `detail`, `is_default`) VALUES
(1, '张三', '13800000001', '广东省', '广州市', '天河区', '某某大学东校区3栋520室', 1),
(1, '张三', '13800000001', '广东省', '广州市', '天河区', '某某大学图书馆1楼', 0),
(2, '李四', '13800000002', '广东省', '广州市', '番禺区', '某某大学西校区5栋101室', 1),
(5, '小明', '13800000005', '广东省', '广州市', '天河区', '某某大学南校区7栋202室', 1);

-- 骑手
INSERT INTO `rider` (`user_id`, `real_name`, `phone`, `status`) VALUES
(3, '王五', '13800000003', 'IDLE');

-- 订单 (用户1=张三，用户2=李四)
INSERT INTO `order_info` (`order_no`, `user_id`, `merchant_id`, `address_id`, `rider_id`, `total_amount`, `delivery_fee`, `status`, `remark`, `pay_time`) VALUES
('OD20260617100001', 1, 1, 1, NULL, 37.90, 3.00, 'COMPLETED', '多加辣谢谢', '2026-06-17 10:30:00'),
('OD20260617100002', 1, 3, 1, NULL, 28.00, 2.00, 'PAID', '', '2026-06-17 11:00:00'),
('OD20260617100003', 2, 2, 3, NULL, 35.50, 2.00, 'PREPARING', '不要香菜', '2026-06-17 11:30:00'),
('OD20260617100004', 2, 4, 3, NULL, 22.00, 3.00, 'PENDING', '', NULL),
('OD20260617100005', 1, 5, 1, NULL, 15.00, 2.00, 'CANCELLED', '', NULL);

-- 更新订单完成时间
UPDATE `order_info` SET `complete_time`='2026-06-17 11:10:00' WHERE `order_no`='OD20260617100001';

-- 订单明细
INSERT INTO `order_item` (`order_id`, `dish_id`, `dish_name`, `price`, `quantity`) VALUES
-- 订单1: 单人炸鸡套餐x1 + 薯条x1 + 冰可乐x2
(1, 4, '单人炸鸡套餐', 22.00, 1),
(1, 8, '薯条', 6.00, 1),
(1, 9, '冰可乐', 4.00, 2),
-- 订单2: 经典珍珠奶茶x1 + 抹茶奶盖x1
(2, 18, '经典珍珠奶茶', 12.00, 1),
(2, 19, '抹茶奶盖', 16.00, 1),
-- 订单3: 肥牛卷x2 + 金针菇x1 + 方便面x1
(3, 10, '肥牛卷', 8.00, 2),
(3, 14, '金针菇', 2.50, 1),
(3, 16, '方便面', 2.00, 1),
-- 订单4: 腊味煲仔饭x1
(4, 26, '腊味煲仔饭', 22.00, 1),
-- 订单5: 牛肉拉面x1
(5, 32, '牛肉拉面', 15.00, 1);

-- 评价
INSERT INTO `review` (`order_id`, `user_id`, `merchant_id`, `rating`, `content`, `reply`) VALUES
(1, 1, 1, 5, '炸鸡超级好吃！外酥里嫩，配送也很快，推荐推荐！', '感谢同学的好评，我们会继续努力！'),
(5, 1, 5, 4, '拉面不错，但汤有点咸了，其他都挺好。', '抱歉给您带来不好的体验，我们会改进！');

-- 购物车
INSERT INTO `cart` (`user_id`) VALUES (1), (2), (5);

-- 购物车明细 (用户1=张三的购物车)
INSERT INTO `cart_item` (`cart_id`, `dish_id`, `quantity`) VALUES
(1, 5, 2),   -- 奥尔良烤翅 x2
(1, 9, 1),   -- 冰可乐 x1
(2, 18, 1),  -- 经典珍珠奶茶 x1
(2, 20, 1),  -- 芋泥波波奶茶 x1
(3, 26, 1);  -- 腊味煲仔饭 x1

-- 聊天记录
INSERT INTO `chat_message` (`user_id`, `content`, `reply`) VALUES
(1, '你好', '嗨！我是小园，你的校园外卖AI助手 🎓✨ 有什么可以帮你的吗？'),
(1, '今天有什么好吃的推荐', '校园炸鸡店的香辣鸡腿只要¥9.9，外酥里嫩超级受欢迎！老王麻辣烫的肥牛卷也很赞哦~ 想吃什么类型的？我可以帮你推荐！'),
(1, '帮我推荐个炸鸡', '校园炸鸡店的「单人炸鸡套餐」¥22，鸡腿+鸡翅+薯条+可乐，性价比超高！还有「奥尔良烤翅」4只装¥12，甜香入味，吃了都说好 ✨'),
(2, '怎么下单', '下单超简单的！👇\n1. 首页浏览商家，点进去看菜单\n2. 喜欢的菜品加入购物车\n3. 去购物车确认，点「去下单」\n4. 选收货地址，提交订单\n5. 支付完成就等美食送到啦！'),
(2, '配送费多少钱', '不同商家配送费不一样哦，一般校园内2-5元。比如校园炸鸡店配送费3元，水果捞只要1元~ 商家详情页可以看到具体金额！');

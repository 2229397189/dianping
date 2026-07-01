-- =====================================================
-- 黑马点评 初始化数据SQL
-- =====================================================

USE `hm_dianping`;

-- 插入店铺类型
INSERT INTO `tb_shop_type` VALUES (1, '美食', '/static/images/types/food.png', 1, NOW(), NOW());
INSERT INTO `tb_shop_type` VALUES (2, '娱乐', '/static/images/types/fun.png', 2, NOW(), NOW());
INSERT INTO `tb_shop_type` VALUES (3, '酒店', '/static/images/types/hotel.png', 3, NOW(), NOW());
INSERT INTO `tb_shop_type` VALUES (4, '丽人', '/static/images/types/beauty.png', 4, NOW(), NOW());
INSERT INTO `tb_shop_type` VALUES (5, '购物', '/static/images/types/shopping.png', 5, NOW(), NOW());

-- 插入示例商户数据（含经纬度用于GEO查询）
INSERT INTO `tb_shop` VALUES 
(1, 1, '老王烧烤', '["https://img.example.com/bbq.jpg"]', '北京市朝阳区三里屯路19号', 116.456, 39.935, 80, 2500, 500, 5, '17:00-次日02:00', NOW(), NOW()),
(2, 1, '川味小厨', '["https://img.example.com/sichuan.jpg"]', '北京市海淀区中关村大街27号', 116.310, 39.987, 60, 1800, 320, 4, '10:00-22:00', NOW(), NOW()),
(3, 1, '星巴克咖啡', '["https://img.example.com/starbucks.jpg"]', '北京市东城区王府井大街138号', 116.412, 39.915, 45, 5200, 1200, 5, '07:00-22:00', NOW(), NOW()),
(4, 2, '万达影城', '["https://img.example.com/cinema.jpg"]', '北京市朝阳区建国路88号', 116.480, 39.909, 55, 3000, 800, 4, '09:00-23:30', NOW(), NOW()),
(5, 3, '希尔顿酒店', '["https://img.example.com/hilton.jpg"]', '北京市朝阳区东三环北路东方路1号', 116.463, 39.953, 688, 850, 2100, 5, '全天', NOW(), NOW()),
(6, 1, '海底捞火锅', '["https://img.example.com/haidilao.jpg"]', '北京市西城区西单北大街133号', 116.375, 39.913, 125, 4500, 2800, 5, '09:00-次日07:00', NOW(), NOW()),
(7, 4, '丝域养发馆', '["https://img.example.com/hair.jpg"]', '北京市朝阳区望京SOHO T1', 116.479, 39.995, 298, 600, 150, 4, '10:00-21:00', NOW(), NOW()),
(8, 5, 'SKP购物中心', '["https://img.example.com/skp.jpg"]', '北京市朝阳区建国路87号', 116.456, 39.907, 2000, 12000, 3500, 5, '10:00-22:00', NOW(), NOW()),
(9, 1, '肯德基(KFC)', '["https://img.example.com/kfc.jpg"]', '北京市丰台区南三环西路16号', 116.377, 39.859, 38, 6800, 1900, 4, '06:00-23:00', NOW(), NOW()),
(10, 2, '欢乐谷', '["https://img.example.com/happyvalley.jpg"]', '北京市朝阳区东四环四方桥', 116.488, 39.869, 280, 4200, 1600, 5, '09:00-18:00', NOW(), NOW());

-- 插入示例用户
INSERT INTO `tb_user` VALUES 
(1, '13800138001', '', '探店达人小明', 'https://img.example.com/avatar1.jpg', NOW(), NOW()),
(2, '13800138002', '', '美食家小红', 'https://img.example.com/avatar2.jpg', NOW(), NOW()),
(3, '13800138003', '', '旅行者阿杰', 'https://img.example.com/avatar3.jpg', NOW(), NOW()),
(4, '13900139001', '', '新用户小李', '', NOW(), NOW());

-- 插入示例优惠券
INSERT INTO `tb_voucher` VALUES 
(1, 1, '老王烧烤代金券', '满100减20', '满100可用', 10000, 2000, 1, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), NOW(), NOW()),
(2, 3, '星巴克折扣券', '全场8折', '全场饮品8折', 0, 8000, 2, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), NOW(), NOW()),
(3, 6, '海底捞秒杀券', '限时秒杀！', '仅限堂食', 50, 4000, 3, 1, NOW(), DATE_ADD(NOW(), INTERVAL 7 DAY), NOW(), NOW());

-- 插入秒杀优惠券
INSERT INTO `tb_seckill_voucher` VALUES 
(1, 3, 100, NOW(), DATE_ADD(NOW(), INTERVAL 24 HOUR), NOW(), NOW());

-- 插入示例博客
INSERT INTO `tb_blog` VALUES 
(1, 1, 1, b'1', 256, '老王烧烤探店｜北京最正宗的东北烤串🔥', '["https://img.example.com/blog1.jpg","https://img.example.com/blog1_2.jpg"]', '今天来打卡了传说中的老王烧烤，真的太赞了！羊肉串肥瘦相间，外焦里嫩...', NOW(), NOW()),
(2, 3, 2, b'1', 189, '星巴克隐藏菜单大揭秘☕', '["https://img.example.com/blog2.jpg"]', '作为一个资深星巴克爱好者，今天给大家分享几个超好喝的隐藏菜单...', NOW(), NOW()),
(3, 6, 1, b'0', 89, '海底捞过生日是什么体验🎂', '["https://img.example.com/blog3.jpg","https://img.example.com/blog3_2.jpg"]', '朋友过生日选了海底捞，服务真的太贴心了！唱生日歌、送蛋糕、还有各种小礼物...', NOW(), NOW()),
(4, 10, 2, b'1', 342, '欢乐谷一日游攻略🎢', '["https://img.example.com/blog4.jpg","https://img.example.com/blog4_2.jpg","https://img.example.com/blog4_3.jpg"]', '周末和朋友们去了欢乐谷，整理了一份超详细的游玩攻略...', NOW(), NOW());

-- 插入关注关系
INSERT INTO `tb_follow` VALUES (1, 1, 2, NOW()), (1, 1, 3, NOW()), (2, 2, 1, NOW()), (2, 2, 3, NOW()), (3, 3, 1, NOW()), (4, 4, 1, NOW());

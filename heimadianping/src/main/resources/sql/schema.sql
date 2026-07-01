-- =====================================================
-- 黑马点评 数据库建表SQL
-- 技术栈: SpringBoot + MyBatis-Plus + Redis + MySQL
-- =====================================================

CREATE DATABASE IF NOT EXISTS `hm_dianping` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `hm_dianping`;

-- -----------------------------------------------------
-- 1. 用户表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_user`;
CREATE TABLE `tb_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `phone` varchar(11) NOT NULL COMMENT '手机号码',
  `password` varchar(128) DEFAULT '' COMMENT '密码（加密存储）',
  `nick_name` varchar(32) DEFAULT '' COMMENT '昵称',
  `icon` varchar(255) DEFAULT '' COMMENT '头像URL',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- -----------------------------------------------------
-- 2. 商户/店铺信息表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_shop`;
CREATE TABLE `tb_shop` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `type_id` bigint(20) DEFAULT NULL COMMENT '店铺类型ID',
  `name` varchar(64) NOT NULL COMMENT '店铺名称',
  `images` text COMMENT '图片列表，JSON数组格式',
  `address` varchar(255) DEFAULT '' COMMENT '地址',
  `x` double DEFAULT '0' COMMENT '经度',
  `y` double DEFAULT '0' COMMENT '纬度',
  `avg_price` int(11) DEFAULT '0' COMMENT '人均消费/元',
  `sales` int(11) DEFAULT '0' COMMENT '销量',
  `comments` int(11) DEFAULT '0' COMMENT '评论数',
  `score` int(11) DEFAULT '0' COMMENT '评分（1-5）',
  `open_hours` varchar(32) DEFAULT '' COMMENT '营业时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_type_id` (`type_id`),
  KEY `idx_xy` (`x`, `y`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户信息表';

-- -----------------------------------------------------
-- 3. 店铺类型表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_shop_type`;
CREATE TABLE `tb_shop_type` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(16) NOT NULL COMMENT '类型名称',
  `icon` varchar(255) DEFAULT '' COMMENT '图标',
  `sort` int(11) DEFAULT '0' COMMENT '排序序号',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺类型';

-- -----------------------------------------------------
-- 4. 优惠券表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_voucher`;
CREATE TABLE `tb_voucher` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `shop_id` bigint(20) DEFAULT NULL COMMENT '所属商铺ID',
  `title` varchar(64) NOT NULL COMMENT '优惠券标题',
  `sub_title` varchar(64) DEFAULT '' COMMENT '副标题',
  `rules` varchar(100) DEFAULT '' COMMENT '使用规则',
  `pay_value` int(11) DEFAULT '0' COMMENT '支付金额，单位：分',
  `actual_value` int(11) DEFAULT '0' COMMENT '抵扣金额，单位：分',
  `type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '类型：1-代金券 2-折扣券 3-兑换券/秒杀券',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态：1-上架 2-下架',
  `begin_time` datetime DEFAULT NULL COMMENT '生效开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '生效结束时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_shop_id` (`shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表';

-- -----------------------------------------------------
-- 5. 秒杀优惠券表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_seckill_voucher`;
CREATE TABLE `tb_seckill_voucher` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `voucher_id` bigint(20) NOT NULL COMMENT '关联的优惠券ID',
  `stock` int(11) NOT NULL COMMENT '库存',
  `begin_time` datetime NOT NULL COMMENT '秒杀开始时间',
  `end_time` datetime NOT NULL COMMENT '秒杀结束时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_voucher_id` (`voucher_id`),
  KEY `idx_begin_end` (`begin_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀优惠券';

-- -----------------------------------------------------
-- 6. 优惠券订单表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_voucher_order`;
CREATE TABLE `tb_voucher_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '下单用户ID',
  `voucher_id` bigint(20) NOT NULL COMMENT '优惠券ID',
  `payment` tinyint(4) NOT NULL DEFAULT '1' COMMENT '支付状态：1-未支付 2-已支付 3-已退款',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_voucher` (`user_id`, `voucher_id`) COMMENT '保证一人一单'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券订单';

-- -----------------------------------------------------
-- 7. 探店博客/点评表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_blog`;
CREATE TABLE `tb_blog` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `shop_id` bigint(20) DEFAULT NULL COMMENT '关联商铺ID',
  `user_id` bigint(20) NOT NULL COMMENT '发布者ID',
  `is_liked` bit(1) NOT NULL DEFAULT b'0' COMMENT '当前登录用户是否点赞',
  `liked` int(11) DEFAULT '0' COMMENT '总点赞数',
  `title` varchar(64) DEFAULT '' COMMENT '标题',
  `images` text COMMENT '图片列表，JSON数组',
  `content` text COMMENT '正文内容',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_liked` (`liked`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='探店博客表';

-- -----------------------------------------------------
-- 8. 用户关注关系表
-- -----------------------------------------------------
DROP TABLE IF EXISTS `tb_follow`;
CREATE TABLE `tb_follow` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '关注者ID',
  `follow_user_id` bigint(20) NOT NULL COMMENT '被关注者ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follow` (`user_id`, `follow_user_id`) COMMENT '防止重复关注'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关注关系表';

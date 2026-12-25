-- JoyHome 数据库初始化脚本（全新部署使用）
-- 用法：mysql -uroot -p < init.sql

CREATE DATABASE IF NOT EXISTS `JoyHome`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `JoyHome`;

-- 家庭成员基本信息表
CREATE TABLE IF NOT EXISTS `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '姓名',
  `gender` tinyint NOT NULL DEFAULT '0' COMMENT '性别：0-未知，1-男，2-女',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '服务端头像访问地址',
  `birth_time` datetime DEFAULT NULL COMMENT '出生年月日时分',
  `relation` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '家庭关系，如父亲/母亲/儿子/女儿',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭成员基本信息表';

-- 账号表
CREATE TABLE IF NOT EXISTS `account` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `phone`         VARCHAR(20)  NOT NULL COMMENT '手机号（登录账号）',
  `password`      VARCHAR(100) NOT NULL COMMENT '密码（当前明文，后续改 BCrypt）',
  `user_id`       BIGINT       NULL COMMENT '关联的家庭成员ID',
  `token_version` INT          NOT NULL DEFAULT 0 COMMENT 'token版本，退出登录时递增',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账号表';

-- 家庭空间表请在本脚本完成后执行：sql/family_schema.sql

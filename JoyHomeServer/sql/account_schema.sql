-- 账号表：手机号 + 密码
USE `JoyHome`;

CREATE TABLE IF NOT EXISTS `account` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `phone`       VARCHAR(20)  NOT NULL COMMENT '手机号（登录账号）',
  `password`    VARCHAR(100) NOT NULL COMMENT '密码（当前明文，后续改 BCrypt）',
  `user_id`     BIGINT       NULL COMMENT '关联的家庭成员ID',
  `token_version` INT        NOT NULL DEFAULT 0 COMMENT 'token版本，每次登录或退出登录时递增',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账号表';

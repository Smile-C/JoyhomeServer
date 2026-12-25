-- 家庭空间、成员、邀请码和双向关系表。
-- 已有数据库执行一次；全新部署也可以执行本脚本。
USE `JoyHome`;

CREATE TABLE IF NOT EXISTS `family_space` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL,
  `owner_user_id` BIGINT NOT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_family_owner` (`owner_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭空间';

CREATE TABLE IF NOT EXISTS `family_member` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `family_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `role` VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  `joined_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_family_member` (`family_id`, `user_id`),
  KEY `idx_member_user` (`user_id`),
  CONSTRAINT `fk_member_family` FOREIGN KEY (`family_id`) REFERENCES `family_space` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭成员';

CREATE TABLE IF NOT EXISTS `family_invitation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `family_id` BIGINT NOT NULL,
  `inviter_id` BIGINT NOT NULL,
  `code` VARCHAR(16) NOT NULL,
  `relation_code` VARCHAR(20) NOT NULL,
  `relation_label` VARCHAR(20) NOT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  `expires_at` DATETIME NOT NULL,
  `accepted_user_id` BIGINT NULL,
  `target_user_id` BIGINT NULL,
  `accepted_at` DATETIME NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_invitation_code` (`code`),
  KEY `idx_invitation_family` (`family_id`),
  KEY `idx_invitation_target` (`target_user_id`),
  CONSTRAINT `fk_invitation_family` FOREIGN KEY (`family_id`) REFERENCES `family_space` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭邀请码';

CREATE TABLE IF NOT EXISTS `family_relationship` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `family_id` BIGINT NOT NULL,
  `from_user_id` BIGINT NOT NULL,
  `to_user_id` BIGINT NOT NULL,
  `relation_code` VARCHAR(20) NOT NULL,
  `relation_label` VARCHAR(20) NOT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
  `created_by` BIGINT NOT NULL,
  `confirmed_at` DATETIME NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_family_relationship` (`family_id`, `from_user_id`, `to_user_id`),
  KEY `idx_relationship_from` (`family_id`, `from_user_id`),
  CONSTRAINT `fk_relationship_family` FOREIGN KEY (`family_id`) REFERENCES `family_space` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭双向关系';

-- 为已有账号赵冀川（或数据库中尚未加入家庭的账号）建立默认家庭空间。
INSERT INTO `family_space` (`name`, `owner_user_id`)
SELECT CONCAT(u.`name`, '的家庭'), u.`id`
FROM `user` u
LEFT JOIN `family_space` f ON f.`owner_user_id` = u.`id`
LEFT JOIN `family_member` m ON m.`user_id` = u.`id` AND m.`status` = 'ACTIVE'
WHERE f.`id` IS NULL AND m.`id` IS NULL
  AND u.`id` = (SELECT MIN(id) FROM `user` WHERE `name` = '赵冀川');

INSERT INTO `family_member` (`family_id`, `user_id`, `role`, `status`)
SELECT f.`id`, f.`owner_user_id`, 'OWNER', 'ACTIVE'
FROM `family_space` f
LEFT JOIN `family_member` m ON m.`family_id` = f.`id` AND m.`user_id` = f.`owner_user_id`
WHERE m.`id` IS NULL;

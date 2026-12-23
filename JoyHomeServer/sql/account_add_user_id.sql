-- 为已存在的 account 表补充 user_id 关联字段（一次性迁移）
USE `JoyHome`;

ALTER TABLE `account`
  ADD COLUMN `user_id` BIGINT NULL COMMENT '关联的家庭成员ID' AFTER `password`,
  ADD UNIQUE KEY `uk_user_id` (`user_id`);

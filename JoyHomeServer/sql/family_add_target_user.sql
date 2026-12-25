-- 已执行过旧版 family_schema.sql 的数据库补充待确认邀请字段。
USE `JoyHome`;

ALTER TABLE `family_invitation`
  ADD COLUMN `target_user_id` BIGINT NULL AFTER `accepted_user_id`,
  ADD KEY `idx_invitation_target` (`target_user_id`);

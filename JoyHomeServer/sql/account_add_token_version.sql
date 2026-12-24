-- 为 account 表增加 token 版本号，登录或退出登录时递增使旧 token 失效
USE `JoyHome`;

ALTER TABLE `account`
  ADD COLUMN `token_version` INT NOT NULL DEFAULT 0 COMMENT 'token版本，每次登录或退出登录时递增' AFTER `user_id`;

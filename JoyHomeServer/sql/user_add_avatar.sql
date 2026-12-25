-- 为 user 表添加头像字段（一次性迁移）
USE `JoyHome`;

ALTER TABLE `user`
  ADD COLUMN `avatar` VARCHAR(255) NULL COMMENT '服务端头像访问地址' AFTER `phone`;

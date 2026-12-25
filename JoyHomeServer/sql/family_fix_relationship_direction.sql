-- 修复早期版本把邀请人和被邀请人的关系方向写反的问题。
-- 执行前请备份数据库；脚本只处理由已接受邀请码生成的关系记录。
USE `JoyHome`;

-- 邀请人 -> 被邀请人：使用邀请时选择的关系，例如“父亲”。
UPDATE `family_relationship` r
JOIN `family_invitation` i
  ON i.`family_id` = r.`family_id`
 AND i.`inviter_id` = r.`from_user_id`
 AND i.`accepted_user_id` = r.`to_user_id`
 AND i.`status` = 'ACCEPTED'
SET r.`relation_code` = i.`relation_code`,
    r.`relation_label` = i.`relation_label`;

-- 被邀请人 -> 邀请人：写入反向关系，例如“儿子/女儿”。
UPDATE `family_relationship` r
JOIN `family_invitation` i
  ON i.`family_id` = r.`family_id`
 AND i.`accepted_user_id` = r.`from_user_id`
 AND i.`inviter_id` = r.`to_user_id`
 AND i.`status` = 'ACCEPTED'
JOIN `user` inviter ON inviter.`id` = i.`inviter_id`
SET r.`relation_code` = CASE i.`relation_code`
        WHEN 'PARENT' THEN 'CHILD'
        WHEN 'CHILD' THEN 'PARENT'
        ELSE i.`relation_code`
    END,
    r.`relation_label` = CASE
        WHEN i.`relation_code` = 'PARENT'
            THEN CASE WHEN inviter.`gender` = 2 THEN '女儿' ELSE '儿子' END
        WHEN i.`relation_code` = 'CHILD'
            THEN CASE WHEN inviter.`gender` = 2 THEN '母亲' ELSE '父亲' END
        WHEN i.`relation_code` = 'SPOUSE' AND i.`relation_label` = '妻子' THEN '丈夫'
        WHEN i.`relation_code` = 'SPOUSE' AND i.`relation_label` = '丈夫' THEN '妻子'
        WHEN i.`relation_code` = 'SPOUSE'
            THEN CASE WHEN inviter.`gender` = 2 THEN '妻子' ELSE '丈夫' END
        WHEN i.`relation_code` = 'SIBLING' THEN '兄弟姐妹'
        ELSE '家庭成员'
    END;

-- ============================================================================
-- 家记 V3：空间角色体系改造
--   · homelog_space 补 status/updated_at；homelog_message 补 type/ref_id
--   · 新建邀请表 homelog_invitation；补齐 owner 成员记录
--   · 角色重排：1=owner 2=admin 3=member 4=readonly；成员表补 status/nickname/updated_at
--   · 注意：role 数值语义变更，必须与配套代码（Role.java/role.ts）同批上线
-- ============================================================================

ALTER TABLE `homelog_space`
    ADD COLUMN `status`     TINYINT  NOT NULL DEFAULT 1
        COMMENT '状态：1=正常 2=已解散' AFTER `owner_id`,
    ADD COLUMN `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

ALTER TABLE `homelog_message`
    ADD COLUMN `type` VARCHAR(32) NOT NULL DEFAULT 'record'
        COMMENT '类型：record=记录相关 remind=提醒 family_invitation=入家邀请 family_result=邀请回执'
        AFTER `user_id`,
    ADD COLUMN `ref_id` BIGINT DEFAULT NULL
        COMMENT '业务引用ID：family_invitation/family_result 类消息指向 homelog_invitation.id'
        AFTER `record_id`,
    ADD KEY `idx_type_user` (`type`, `user_id`, `is_read`);

CREATE TABLE IF NOT EXISTS `homelog_invitation` (
    `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_id`     BIGINT      NOT NULL COMMENT '目标空间ID',
    `inviter_id`   BIGINT      NOT NULL COMMENT '邀请人用户ID',
    `invitee_id`   BIGINT      NOT NULL COMMENT '被邀请人用户ID（必须是系统内已存在账号）',
    `role`         TINYINT     NOT NULL COMMENT '授予角色：2=admin 3=member 4=readonly',
    `status`       TINYINT     NOT NULL DEFAULT 1 COMMENT '1=pending 2=accepted 3=rejected 4=cancelled',
    `created_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发起时间',
    `responded_at` DATETIME    DEFAULT NULL COMMENT '应答时间',
    PRIMARY KEY (`id`),
    KEY `idx_space_status`   (`space_id`, `status`),
    KEY `idx_invitee_status` (`invitee_id`, `status`),
    KEY `idx_inviter`        (`inviter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='家庭空间邀请表';

INSERT IGNORE INTO `homelog_space_member`
    (`space_id`, `user_id`, `role`, `receive_mail`, `created_at`)
SELECT s.`id`, s.`owner_id`, 1, 1, NOW()
  FROM `homelog_space` s
 WHERE s.`owner_id` IS NOT NULL
   AND NOT EXISTS (
         SELECT 1 FROM `homelog_space_member` m
          WHERE m.`space_id` = s.`id`
            AND m.`user_id`  = s.`owner_id`
   );

UPDATE `homelog_space_member` sm
  JOIN `homelog_space` s ON s.`id` = sm.`space_id`
   SET sm.`role` = CASE
         WHEN sm.`user_id` = s.`owner_id` THEN 1
         WHEN sm.`role` = 1               THEN 2
         WHEN sm.`role` = 2               THEN 3
         WHEN sm.`role` = 3               THEN 4
         ELSE sm.`role`
     END;

ALTER TABLE `homelog_space_member`
    MODIFY COLUMN `role` TINYINT NOT NULL
        COMMENT '角色：1=owner 所有者 2=admin 管理员 3=member 普通成员 4=readonly 只读',
    ADD COLUMN `status`     TINYINT     NOT NULL DEFAULT 1
        COMMENT '状态：1=active 在籍 2=left 已退出 3=removed 已移除' AFTER `role`,
    ADD COLUMN `nickname`   VARCHAR(32) DEFAULT NULL
        COMMENT '该空间内显示名' AFTER `status`,
    ADD COLUMN `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';


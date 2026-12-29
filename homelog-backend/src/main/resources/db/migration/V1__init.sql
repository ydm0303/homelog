-- ============================================================================
-- 家记 V1 基线迁移：建库 + 7 张业务表（homelog_ 前缀）+ 种子数据
--   · 表：user / space / space_member / module / field / record / message
--   · 种子：默认空间(id=1) + 4 个内置模块(drug/todo/note/idoc) + 全部字段定义
--   · 约定：utf8mb4；不建外键（应用层维护引用完整性）；INSERT IGNORE 幂等
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `homelog` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE `homelog`;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `homelog_user`;

CREATE TABLE `homelog_user` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username`      VARCHAR(64)  NOT NULL COMMENT '登录名/邮箱',
    `password`      VARCHAR(128) NOT NULL COMMENT 'BCrypt加密密码',
    `email`         VARCHAR(128) DEFAULT NULL COMMENT '接收提醒邮箱',
    `nick_name`     VARCHAR(64)  DEFAULT NULL COMMENT '昵称/显示名',
    `avatar`        VARCHAR(255) DEFAULT NULL COMMENT '头像相对路径',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

DROP TABLE IF EXISTS `homelog_space`;

CREATE TABLE `homelog_space` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name`        VARCHAR(64) NOT NULL COMMENT '空间名称',
    `owner_id`    BIGINT      NOT NULL COMMENT '创建人/管理员用户ID',
    `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='家庭空间表';

DROP TABLE IF EXISTS `homelog_space_member`;

CREATE TABLE `homelog_space_member` (
    `id`             BIGINT  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_id`       BIGINT  NOT NULL COMMENT '空间ID',
    `user_id`        BIGINT  NOT NULL COMMENT '用户ID',
    `role`           TINYINT NOT NULL COMMENT '角色：1=管理员 2=可编辑 3=只读',
    `receive_mail`   TINYINT NOT NULL DEFAULT 1 COMMENT '是否接收邮件提醒：1=是 0=否',
    `created_at`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_space_user` (`space_id`, `user_id`),
    KEY `idx_user` (`user_id`),
    KEY `idx_space_role` (`space_id`, `role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='空间成员表';

DROP TABLE IF EXISTS `homelog_module`;

CREATE TABLE `homelog_module` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_id`      BIGINT      NOT NULL COMMENT '所属空间ID',
    `module_key`    VARCHAR(64) NOT NULL COMMENT '模块稳定标识（药品:drug, 待办:todo, 相册:note, 证件:idoc）',
    `name`          VARCHAR(64) NOT NULL COMMENT '显示名称（管理员可改别名）',
    `module_type`   TINYINT     NOT NULL COMMENT '模块类型：1=内置预制 2=自定义表单',
    `is_enable`     TINYINT     NOT NULL DEFAULT 1 COMMENT '是否启用：1=启用 0=禁用（数据保留）',
    `show_in_home`  TINYINT     NOT NULL DEFAULT 1 COMMENT '是否在首页看板展示：1=是 0=否',
    `sort_order`    INT         NOT NULL DEFAULT 0 COMMENT '菜单排序，越小越靠前',
    `config_json`   TEXT        DEFAULT NULL COMMENT '模块级扩展配置(JSON)',
    `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_module` (`space_id`, `module_key`),
    KEY `idx_space_enable` (`space_id`, `is_enable`),
    KEY `idx_space_sort` (`space_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='模块表（预制+自定义）';

DROP TABLE IF EXISTS `homelog_field`;

CREATE TABLE `homelog_field` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `module_id`     BIGINT       NOT NULL COMMENT '所属模块ID',
    `field_key`     VARCHAR(64)  NOT NULL COMMENT '字段标识（英文，如 drug_name, expire_date）',
    `field_label`   VARCHAR(64)  NOT NULL COMMENT '字段中文标签',
    `field_type`    VARCHAR(32)  NOT NULL COMMENT '字段类型：text/textarea/number/date/image/member/select/multi_select/tag/boolean',
    `is_required`   TINYINT      NOT NULL DEFAULT 0 COMMENT '是否必填：1=是 0=否',
    `is_private`    TINYINT      NOT NULL DEFAULT 0 COMMENT '仅管理员可见：1=是 0=否',
    `options_json`  TEXT         DEFAULT NULL COMMENT '单选/多选选项 JSON，格式：[{"label":"高","value":"high"},...]',
    `sort_order`    INT          NOT NULL DEFAULT 0 COMMENT '字段排序',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_field` (`module_id`, `field_key`),
    KEY `idx_module` (`module_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='字段元数据表';

DROP TABLE IF EXISTS `homelog_record`;

CREATE TABLE `homelog_record` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_id`      BIGINT       NOT NULL COMMENT '所属空间ID',
    `module_id`     BIGINT       NOT NULL COMMENT '所属模块ID',
    `title`         VARCHAR(128) DEFAULT NULL COMMENT '记录标题（搜索/列表展示用）',
    `creator_id`    BIGINT       NOT NULL COMMENT '创建者用户ID',
    `is_private`    TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    `tags`          VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔',
    `remind_date`   DATE         DEFAULT NULL COMMENT '提醒日期（药品到期/待办截止/证件到期）',
    `data_json`     JSON         NOT NULL COMMENT '字段值存储 {fieldKey: value}，NOT NULL 保证有值',
    `images_json`   JSON         DEFAULT NULL COMMENT '图片URL数组（相对路径：/uploads/{moduleKey}/{recordId}/xxx.jpg）',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_space_module` (`space_id`, `module_id`),
    KEY `idx_remind` (`remind_date`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_created` (`created_at`),
    KEY `idx_space_module_remind` (`space_id`, `module_id`, `remind_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通用记录表（EAV+JSON）';

DROP TABLE IF EXISTS `homelog_message`;

CREATE TABLE `homelog_message` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_id`    BIGINT       NOT NULL COMMENT '所属空间ID',
    `user_id`     BIGINT       NOT NULL COMMENT '接收人用户ID',
    `record_id`   BIGINT       DEFAULT NULL COMMENT '关联记录ID',
    `content`     VARCHAR(255) NOT NULL COMMENT '消息内容',
    `is_read`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读：1=已读 0=未读',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`, `is_read`),
    KEY `idx_space_user` (`space_id`, `user_id`),
    KEY `idx_record` (`record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息中心表';

INSERT IGNORE INTO `homelog_space` (`id`, `name`, `owner_id`, `created_at`)
VALUES (1, '我的家庭', 1, CURRENT_TIMESTAMP);

INSERT IGNORE INTO `homelog_module` (`id`, `space_id`, `module_key`, `name`, `module_type`, `is_enable`, `show_in_home`, `sort_order`, `config_json`, `created_at`)
VALUES
    (1, 1, 'drug',   '药品档案',   1, 1, 1, 10, NULL, CURRENT_TIMESTAMP),
    (2, 1, 'todo',   '家庭待办',   1, 1, 1, 20, NULL, CURRENT_TIMESTAMP),
    (3, 1, 'note',   '生活记事相册', 1, 1, 1, 30, NULL, CURRENT_TIMESTAMP),
    (4, 1, 'idoc',   '证件档案',   1, 1, 1, 40, NULL, CURRENT_TIMESTAMP);

INSERT IGNORE INTO `homelog_field` (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    (1,  1, 'drug_name',      '药品名',        'text',        1, 0, NULL, 10),
    (2,  1, 'expire_date',    '有效期',        'date',        1, 0, NULL, 20),
    (3,  1, 'location',       '存放位置',      'text',        0, 0, NULL, 30),
    (4,  1, 'usage_dosage',   '用法用量',      'text',        0, 0, NULL, 40),
    (5,  1, 'indications',    '适用症状',      'text',        0, 0, NULL, 50),
    (6,  1, 'contraindication','禁忌',         'textarea',    0, 0, NULL, 60),
    (7,  1, 'purchase_date',  '购买日期',      'date',        0, 0, NULL, 70),
    (8,  1, 'quantity',       '剩余数量',      'number',      0, 0, NULL, 80),
    (9,  1, 'member_id',      '绑定成员',      'member',      0, 0, NULL, 90),
    (10, 1, 'tags',           '标签',          'tag',         0, 0, NULL, 100),
    (11, 1, 'is_private',     '是否私密',      'boolean',     0, 0, NULL, 110);

INSERT IGNORE INTO `homelog_field` (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    (20, 2, 'title',          '标题',          'text',        1, 0, NULL, 10),
    (21, 2, 'due_date',       '截止日期',      'date',        0, 0, NULL, 20),
    (22, 2, 'assignee_id',    '分配给',        'member',      0, 0, NULL, 30),
    (23, 2, 'priority',       '优先级',        'select',      0, 0, '[{"label":"高","value":"high"},{"label":"中","value":"medium"},{"label":"低","value":"low"}]', 40),
    (24, 2, 'repeat_rule',    '循环规则',      'text',        0, 0, NULL, 50),
    (25, 2, 'remark',         '备注',          'textarea',    0, 0, NULL, 60),
    (26, 2, 'tags',           '标签',          'tag',         0, 0, NULL, 70),
    (27, 2, 'is_private',     '是否私密',      'boolean',     0, 0, NULL, 80);

INSERT IGNORE INTO `homelog_field` (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    (30, 3, 'title',          '标题',          'text',        1, 0, NULL, 10),
    (31, 3, 'content',        '内容',          'textarea',    0, 0, NULL, 20),
    (32, 3, 'images',         '图片',          'image',       0, 0, NULL, 30),
    (33, 3, 'shoot_date',     '拍摄日期',      'date',        0, 0, NULL, 40),
    (34, 3, 'location',       '地点',          'text',        0, 0, NULL, 50),
    (35, 3, 'tags',           '标签',          'tag',         0, 0, NULL, 60),
    (36, 3, 'is_private',     '是否私密',      'boolean',     0, 0, NULL, 70);

INSERT IGNORE INTO `homelog_field` (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    (40, 4, 'doc_type',       '证件类型',      'select',      1, 0,
        '[{"label":"身份证","value":"id_card"},{"label":"护照","value":"passport"},{"label":"驾驶证","value":"driver_license"},{"label":"医保卡","value":"medical_insurance"},{"label":"保单","value":"policy"},{"label":"其他","value":"other"}]', 10),
    (41, 4, 'doc_number',     '证件号',        'text',        1, 1, NULL, 20),
    (42, 4, 'holder_id',      '持有人',        'member',      1, 0, NULL, 30),
    (43, 4, 'issue_date',     '签发日期',      'date',        0, 0, NULL, 40),
    (44, 4, 'expire_date',    '有效期',        'date',        0, 0, NULL, 50),
    (45, 4, 'issue_authority','发证机关',      'text',        0, 0, NULL, 60),
    (46, 4, 'remark',         '备注',          'textarea',    0, 0, NULL, 70),
    (47, 4, 'scan_image',     '扫描件',        'image',       0, 0, NULL, 80),
    (48, 4, 'tags',           '标签',          'tag',         0, 0, NULL, 90),
    (49, 4, 'is_private',     '是否私密',      'boolean',     0, 0, NULL, 100);

SET FOREIGN_KEY_CHECKS = 1;


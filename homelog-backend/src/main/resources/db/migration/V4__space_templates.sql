-- ============================================================================
-- 家记 V4：模块/字段模板表（新空间注册时按模板实例化内置模块，与真实空间解耦）
--   · homelog_module_template / homelog_field_template（只读权威来源）
--   · 从 space 1 的内置模块一次性引导模板数据（module_type=1）
-- ============================================================================

CREATE TABLE IF NOT EXISTS `homelog_module_template` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `module_key`    VARCHAR(64) NOT NULL COMMENT '模块稳定标识（drug/todo/note/idoc）',
    `name`          VARCHAR(64) NOT NULL COMMENT '默认显示名称',
    `module_type`   TINYINT     NOT NULL DEFAULT 1 COMMENT '模块类型：内置预制=1',
    `is_enable`     TINYINT     NOT NULL DEFAULT 1 COMMENT '新空间内是否默认启用',
    `show_in_home`  TINYINT     NOT NULL DEFAULT 1 COMMENT '是否默认在首页看板展示',
    `sort_order`    INT         NOT NULL DEFAULT 0 COMMENT '默认菜单排序',
    `config_json`   TEXT        DEFAULT NULL COMMENT '默认模块级扩展配置(JSON)',
    `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_template_module_key` (`module_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内置模块模板表（新空间实例化来源）';

CREATE TABLE IF NOT EXISTS `homelog_field_template` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `module_key`    VARCHAR(64) NOT NULL COMMENT '所属模板模块标识',
    `field_key`     VARCHAR(64) NOT NULL COMMENT '字段标识（英文，如 drug_name）',
    `field_label`   VARCHAR(64) NOT NULL COMMENT '字段中文标签',
    `field_type`    VARCHAR(32) NOT NULL COMMENT '字段类型：text/textarea/number/date/image/member/select/multi_select/tag/boolean',
    `is_required`   TINYINT     NOT NULL DEFAULT 0 COMMENT '是否必填：1=是 0=否',
    `is_private`    TINYINT     NOT NULL DEFAULT 0 COMMENT '管理档（owner/admin）专属可见：1=是 0=否',
    `options_json`  TEXT        DEFAULT NULL COMMENT '单选/多选选项 JSON',
    `sort_order`    INT         NOT NULL DEFAULT 0 COMMENT '字段排序',
    `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_template_field` (`module_key`, `field_key`),
    KEY `idx_template_module` (`module_key`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内置字段模板表（新空间实例化来源）';

INSERT INTO `homelog_module_template`
    (`module_key`, `name`, `module_type`, `is_enable`, `show_in_home`, `sort_order`, `config_json`)
SELECT m.`module_key`, m.`name`, m.`module_type`, m.`is_enable`,
       m.`show_in_home`, m.`sort_order`, m.`config_json`
  FROM `homelog_module` m
 WHERE m.`space_id` = 1
   AND m.`module_type` = 1
 ORDER BY m.`sort_order`, m.`id`;

INSERT INTO `homelog_field_template`
    (`module_key`, `field_key`, `field_label`, `field_type`,
     `is_required`, `is_private`, `options_json`, `sort_order`)
SELECT m.`module_key`, f.`field_key`, f.`field_label`, f.`field_type`,
       f.`is_required`, f.`is_private`, f.`options_json`, f.`sort_order`
  FROM `homelog_field` f
  JOIN `homelog_module` m ON m.`id` = f.`module_id`
 WHERE m.`space_id` = 1
   AND m.`module_type` = 1
 ORDER BY m.`sort_order`, f.`sort_order`, f.`id`;


-- ============================================================================
-- 家记 V8：去 EAV 化 —— 5 个内置模块改为独立实体表
--   · 新表：homelog_drug / homelog_todo / homelog_note / homelog_idoc / homelog_sidejob
--   · 数据迁移：homelog_record JOIN homelog_module 按 module_key 拆分，
--     字段值从 data_json 抽取为实体列；自定义模块（module_type=2）的记录不迁移。
--   · 保留原记录 ID 写入新表：图片路径 /uploads/{moduleKey}/{recordId}/... 与
--     homelog_message.record_id 的引用因此保持有效。
--   · homelog_message 增加 module_key 列并回填，消息不再依赖 record 反查模块。
-- ============================================================================

USE `homelog`;

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. 药品档案
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `homelog_drug` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID（沿用原 homelog_record.id）',
    `space_id`         BIGINT       NOT NULL COMMENT '所属空间ID',
    `title`            VARCHAR(128) DEFAULT NULL COMMENT '记录标题（默认=药品名）',
    `creator_id`       BIGINT       NOT NULL COMMENT '创建者用户ID',
    `is_private`       TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    `tags`             VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔',
    `remind_date`      DATE         DEFAULT NULL COMMENT '提醒日期（默认=有效期）',
    `drug_name`        VARCHAR(128) NOT NULL COMMENT '药品名',
    `expire_date`      DATE         NOT NULL COMMENT '有效期',
    `location`         VARCHAR(128) DEFAULT NULL COMMENT '存放位置',
    `usage_dosage`     VARCHAR(255) DEFAULT NULL COMMENT '用法用量',
    `indications`      VARCHAR(255) DEFAULT NULL COMMENT '适用症状',
    `contraindication` TEXT         DEFAULT NULL COMMENT '禁忌',
    `purchase_date`    DATE         DEFAULT NULL COMMENT '购买日期',
    `quantity`         INT          DEFAULT NULL COMMENT '剩余数量',
    `unit`             VARCHAR(16)  DEFAULT NULL COMMENT '单位（盒/瓶/袋/支/粒/贴）',
    `min_stock`        INT          DEFAULT NULL COMMENT '最低库存',
    `member_id`        BIGINT       DEFAULT NULL COMMENT '绑定成员用户ID',
    `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_space` (`space_id`),
    KEY `idx_space_remind` (`space_id`, `remind_date`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='药品档案表';

-- ----------------------------------------------------------------------------
-- 2. 家庭待办
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `homelog_todo` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID（沿用原 homelog_record.id）',
    `space_id`     BIGINT       NOT NULL COMMENT '所属空间ID',
    `title`        VARCHAR(128) DEFAULT NULL COMMENT '待办标题',
    `creator_id`   BIGINT       NOT NULL COMMENT '创建者用户ID',
    `is_private`   TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    `tags`         VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔',
    `remind_date`  DATE         DEFAULT NULL COMMENT '提醒日期',
    `due_date`     DATE         DEFAULT NULL COMMENT '截止日期',
    `assignee_id`  BIGINT       DEFAULT NULL COMMENT '分配给（成员用户ID）',
    `priority`     VARCHAR(16)  DEFAULT NULL COMMENT '优先级：high/medium/low',
    `repeat_rule`  VARCHAR(128) DEFAULT NULL COMMENT '循环规则',
    `remark`       TEXT         DEFAULT NULL COMMENT '备注',
    `checked`      TINYINT      NOT NULL DEFAULT 0 COMMENT '已完成：1=是 0=否',
    `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_space` (`space_id`),
    KEY `idx_space_remind` (`space_id`, `remind_date`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='家庭待办表';

-- ----------------------------------------------------------------------------
-- 3. 生活记事相册
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `homelog_note` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID（沿用原 homelog_record.id）',
    `space_id`    BIGINT       NOT NULL COMMENT '所属空间ID',
    `title`       VARCHAR(128) DEFAULT NULL COMMENT '记事标题',
    `creator_id`  BIGINT       NOT NULL COMMENT '创建者用户ID',
    `is_private`  TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    `tags`        VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔',
    `remind_date` DATE         DEFAULT NULL COMMENT '提醒日期',
    `content`     TEXT         DEFAULT NULL COMMENT '内容',
    `images`      JSON         DEFAULT NULL COMMENT '图片相对路径数组（/uploads/note/{recordId}/...）',
    `shoot_date`  DATE         DEFAULT NULL COMMENT '拍摄日期',
    `location`    VARCHAR(128) DEFAULT NULL COMMENT '地点',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_space` (`space_id`),
    KEY `idx_space_remind` (`space_id`, `remind_date`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='生活记事相册表';

-- ----------------------------------------------------------------------------
-- 4. 证件档案
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `homelog_idoc` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID（沿用原 homelog_record.id）',
    `space_id`        BIGINT       NOT NULL COMMENT '所属空间ID',
    `title`           VARCHAR(128) DEFAULT NULL COMMENT '记录标题（可空）',
    `creator_id`      BIGINT       NOT NULL COMMENT '创建者用户ID',
    `is_private`      TINYINT      NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    `tags`            VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔',
    `remind_date`     DATE         DEFAULT NULL COMMENT '提醒日期（默认=有效期）',
    `doc_type`        VARCHAR(32)  NOT NULL COMMENT '证件类型：id_card/passport/driver_license/medical_insurance/policy/other',
    `doc_number`      VARCHAR(128) DEFAULT NULL COMMENT '证件号（私密字段：非管理员不可见）',
    `holder_id`       BIGINT       NOT NULL COMMENT '持有人（成员用户ID）',
    `issue_date`      DATE         DEFAULT NULL COMMENT '签发日期',
    `expire_date`     DATE         DEFAULT NULL COMMENT '有效期',
    `issue_authority` VARCHAR(128) DEFAULT NULL COMMENT '发证机关',
    `remark`          TEXT         DEFAULT NULL COMMENT '备注',
    `images`          JSON         DEFAULT NULL COMMENT '扫描件相对路径数组（/uploads/idoc/{recordId}/...）',
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_space` (`space_id`),
    KEY `idx_space_remind` (`space_id`, `remind_date`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='证件档案表';

-- ----------------------------------------------------------------------------
-- 5. 副业
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `homelog_sidejob` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID（沿用原 homelog_record.id）',
    `space_id`     BIGINT        NOT NULL COMMENT '所属空间ID',
    `title`        VARCHAR(128)  DEFAULT NULL COMMENT '副业名称',
    `creator_id`   BIGINT        NOT NULL COMMENT '创建者用户ID',
    `is_private`   TINYINT       NOT NULL DEFAULT 0 COMMENT '记录级私密：1=仅管理员可见 0=按权限可见',
    `tags`         VARCHAR(255)  DEFAULT NULL COMMENT '标签，逗号分隔',
    `remind_date`  DATE          DEFAULT NULL COMMENT '提醒日期',
    `category`     VARCHAR(32)   DEFAULT NULL COMMENT '副业类型：writing/design/ecommerce/media/translation/coding/live/other',
    `status`       VARCHAR(32)   DEFAULT NULL COMMENT '状态：active/paused/done',
    `start_date`   DATE          DEFAULT NULL COMMENT '开始日期',
    `income`       DECIMAL(12,2) DEFAULT NULL COMMENT '收入(元)',
    `cost`         DECIMAL(12,2) DEFAULT NULL COMMENT '支出(元)',
    `settle_cycle` VARCHAR(16)   DEFAULT NULL COMMENT '结算周期：one_time/daily/weekly/monthly',
    `client`       VARCHAR(128)  DEFAULT NULL COMMENT '客户/平台',
    `owner_id`     BIGINT        DEFAULT NULL COMMENT '负责人（成员用户ID）',
    `remark`       TEXT          DEFAULT NULL COMMENT '备注',
    `images`       JSON          DEFAULT NULL COMMENT '凭证截图相对路径数组（/uploads/sidejob/{recordId}/...）',
    `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_space` (`space_id`),
    KEY `idx_space_remind` (`space_id`, `remind_date`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='副业表';

-- ----------------------------------------------------------------------------
-- 6. 数据迁移：homelog_record → 各实体表（保留原 ID）
--    文本列：NULLIF(NULLIF(JSON_UNQUOTE(...),'null'),'') 统一处理缺失/JSON null/空串
-- ----------------------------------------------------------------------------

INSERT INTO `homelog_drug`
    (`id`, `space_id`, `title`, `creator_id`, `is_private`, `tags`, `remind_date`,
     `drug_name`, `expire_date`, `location`, `usage_dosage`, `indications`, `contraindication`,
     `purchase_date`, `quantity`, `unit`, `min_stock`, `member_id`, `created_at`, `updated_at`)
SELECT
    r.`id`, r.`space_id`, r.`title`, r.`creator_id`, r.`is_private`, r.`tags`, r.`remind_date`,
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.drug_name')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.expire_date')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.location')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.usage_dosage')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.indications')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.contraindication')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.purchase_date')), 'null'), ''),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.quantity')), 'null'), '') AS SIGNED),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.unit')), 'null'), ''),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.min_stock')), 'null'), '') AS SIGNED),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.member_id')), 'null'), '') AS SIGNED),
    r.`created_at`, r.`updated_at`
FROM `homelog_record` r
JOIN `homelog_module` m ON m.`id` = r.`module_id`
WHERE m.`module_key` = 'drug';

INSERT INTO `homelog_todo`
    (`id`, `space_id`, `title`, `creator_id`, `is_private`, `tags`, `remind_date`,
     `due_date`, `assignee_id`, `priority`, `repeat_rule`, `remark`, `checked`, `created_at`, `updated_at`)
SELECT
    r.`id`, r.`space_id`, r.`title`, r.`creator_id`, r.`is_private`, r.`tags`, r.`remind_date`,
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.due_date')), 'null'), ''),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.assignee_id')), 'null'), '') AS SIGNED),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.priority')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.repeat_rule')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.remark')), 'null'), ''),
    CASE COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.checked')), 'null'), 'false')
        WHEN 'true' THEN 1 WHEN '1' THEN 1 ELSE 0 END,
    r.`created_at`, r.`updated_at`
FROM `homelog_record` r
JOIN `homelog_module` m ON m.`id` = r.`module_id`
WHERE m.`module_key` = 'todo';

INSERT INTO `homelog_note`
    (`id`, `space_id`, `title`, `creator_id`, `is_private`, `tags`, `remind_date`,
     `content`, `images`, `shoot_date`, `location`, `created_at`, `updated_at`)
SELECT
    r.`id`, r.`space_id`, r.`title`, r.`creator_id`, r.`is_private`, r.`tags`, r.`remind_date`,
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.content')), 'null'), ''),
    r.`images_json`,
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.shoot_date')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.location')), 'null'), ''),
    r.`created_at`, r.`updated_at`
FROM `homelog_record` r
JOIN `homelog_module` m ON m.`id` = r.`module_id`
WHERE m.`module_key` = 'note';

INSERT INTO `homelog_idoc`
    (`id`, `space_id`, `title`, `creator_id`, `is_private`, `tags`, `remind_date`,
     `doc_type`, `doc_number`, `holder_id`, `issue_date`, `expire_date`, `issue_authority`,
     `remark`, `images`, `created_at`, `updated_at`)
SELECT
    r.`id`, r.`space_id`, r.`title`, r.`creator_id`, r.`is_private`, r.`tags`, r.`remind_date`,
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.doc_type')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.doc_number')), 'null'), ''),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.holder_id')), 'null'), '') AS SIGNED),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.issue_date')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.expire_date')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.issue_authority')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.remark')), 'null'), ''),
    r.`images_json`,
    r.`created_at`, r.`updated_at`
FROM `homelog_record` r
JOIN `homelog_module` m ON m.`id` = r.`module_id`
WHERE m.`module_key` = 'idoc';

INSERT INTO `homelog_sidejob`
    (`id`, `space_id`, `title`, `creator_id`, `is_private`, `tags`, `remind_date`,
     `category`, `status`, `start_date`, `income`, `cost`, `settle_cycle`, `client`,
     `owner_id`, `remark`, `images`, `created_at`, `updated_at`)
SELECT
    r.`id`, r.`space_id`, r.`title`, r.`creator_id`, r.`is_private`, r.`tags`, r.`remind_date`,
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.category')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.status')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.start_date')), 'null'), ''),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.income')), 'null'), '') AS DECIMAL(12,2)),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.cost')), 'null'), '') AS DECIMAL(12,2)),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.settle_cycle')), 'null'), ''),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.client')), 'null'), ''),
    CAST(NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.owner_id')), 'null'), '') AS SIGNED),
    NULLIF(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(r.`data_json`, '$.remark')), 'null'), ''),
    r.`images_json`,
    r.`created_at`, r.`updated_at`
FROM `homelog_record` r
JOIN `homelog_module` m ON m.`id` = r.`module_id`
WHERE m.`module_key` = 'sidejob';

-- ----------------------------------------------------------------------------
-- 7. 消息表：增加 module_key 并回填（此后消息不再依赖 record 反查模块）
-- ----------------------------------------------------------------------------
ALTER TABLE `homelog_message`
    ADD COLUMN `module_key` VARCHAR(32) DEFAULT NULL COMMENT '关联记录所属模块 key' AFTER `record_id`;

UPDATE `homelog_message` msg
JOIN `homelog_record` r ON r.`id` = msg.`record_id`
JOIN `homelog_module` m ON m.`id` = r.`module_id`
SET msg.`module_key` = m.`module_key`;
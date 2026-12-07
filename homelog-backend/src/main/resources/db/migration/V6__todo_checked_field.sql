-- ============================================================================
-- 家记 · Flyway 增量迁移 V6__todo_checked_field.sql
-- 内容：为家庭待办模块补充"已完成"(checked) 布尔字段
-- 幂等：INSERT IGNORE，重复执行不报错、不重复插入
-- ============================================================================

USE `homelog`;

-- 1. space 1 种子待办模块 (module_id=2)，显式 ID 28（V1 待办字段用到 27）
INSERT IGNORE INTO `jj_field`
    (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES (28, 2, 'checked', '已完成', 'boolean', 0, 0, NULL, 90);

-- 2. 回填其他已存在空间的待办模块（通过 module_key='todo' 关联，uk_field 使 IGNORE 生效）
INSERT IGNORE INTO `jj_field`
    (`module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `sort_order`)
SELECT m.`id`, 'checked', '已完成', 'boolean', 0, 0, 90
  FROM `jj_module` m
 WHERE m.`module_key` = 'todo' AND m.`module_type` = 1;

-- 3. 模板表：新注册空间自动带上 checked 字段
INSERT IGNORE INTO `jj_field_template`
    (`module_key`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `sort_order`)
VALUES ('todo', 'checked', '已完成', 'boolean', 0, 0, 90);

-- ============================================================================
-- END OF V6__todo_checked_field.sql
-- ============================================================================
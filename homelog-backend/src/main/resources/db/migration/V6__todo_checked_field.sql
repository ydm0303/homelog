-- ============================================================================
-- 家记 V6：家庭待办模块补充「已完成 checked」布尔字段（种子 + 存量空间回填 + 模板）
-- ============================================================================

INSERT IGNORE INTO `homelog_field`
    (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES (28, 2, 'checked', '已完成', 'boolean', 0, 0, NULL, 90);

INSERT IGNORE INTO `homelog_field`
    (`module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `sort_order`)
SELECT m.`id`, 'checked', '已完成', 'boolean', 0, 0, 90
  FROM `homelog_module` m
 WHERE m.`module_key` = 'todo' AND m.`module_type` = 1;

INSERT IGNORE INTO `homelog_field_template`
    (`module_key`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `sort_order`)
VALUES ('todo', 'checked', '已完成', 'boolean', 0, 0, 90);


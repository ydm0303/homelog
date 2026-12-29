-- ============================================================================
-- 家记 V2：药品档案模块(module_id=1) 补充「单位 unit」「最低库存 min_stock」字段
-- ============================================================================

USE `homelog`;

INSERT IGNORE INTO `homelog_field`
    (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    (12, 1, 'unit',      '单位',      'select', 0, 0,
        '[{"label":"盒","value":"盒"},{"label":"瓶","value":"瓶"},{"label":"袋","value":"袋"},{"label":"支","value":"支"},{"label":"粒","value":"粒"},{"label":"贴","value":"贴"}]', 85),
    (13, 1, 'min_stock', '最低库存',  'number', 0, 0, NULL, 86);


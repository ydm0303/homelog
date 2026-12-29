-- ============================================================================
-- 家记 V7：新增内置模块「副业 sidejob」（模块 id=5 + 13 个字段 id=60-72 + 模板）
-- ============================================================================

INSERT IGNORE INTO `homelog_module`
    (`id`, `space_id`, `module_key`, `name`, `module_type`, `is_enable`, `show_in_home`, `sort_order`, `config_json`, `created_at`)
VALUES (5, 1, 'sidejob', '副业', 1, 1, 1, 50, NULL, CURRENT_TIMESTAMP);

INSERT IGNORE INTO `homelog_field`
    (`id`, `module_id`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    (60, 5, 'title',        '副业名称',   'text',     1, 0, NULL, 10),
    (61, 5, 'category',     '副业类型',   'select',   0, 0,
        '[{"label":"写作","value":"writing"},{"label":"设计","value":"design"},{"label":"电商","value":"ecommerce"},{"label":"自媒体","value":"media"},{"label":"翻译","value":"translation"},{"label":"编程","value":"coding"},{"label":"直播","value":"live"},{"label":"其他","value":"other"}]', 20),
    (62, 5, 'status',       '状态',       'select',   0, 0,
        '[{"label":"进行中","value":"active"},{"label":"暂停","value":"paused"},{"label":"已完成","value":"done"}]', 30),
    (63, 5, 'start_date',   '开始日期',   'date',     0, 0, NULL, 40),
    (64, 5, 'income',       '收入(元)',   'number',   0, 0, NULL, 50),
    (65, 5, 'cost',         '支出(元)',   'number',   0, 0, NULL, 60),
    (66, 5, 'settle_cycle', '结算周期',   'select',   0, 0,
        '[{"label":"单次","value":"one_time"},{"label":"日结","value":"daily"},{"label":"周结","value":"weekly"},{"label":"月结","value":"monthly"}]', 70),
    (67, 5, 'client',       '客户/平台',  'text',     0, 0, NULL, 80),
    (68, 5, 'owner_id',     '负责人',     'member',   0, 0, NULL, 90),
    (69, 5, 'remark',       '备注',       'textarea', 0, 0, NULL, 100),
    (70, 5, 'images',       '凭证截图',   'image',    0, 0, NULL, 110),
    (71, 5, 'tags',         '标签',       'tag',      0, 0, NULL, 120),
    (72, 5, 'is_private',   '是否私密',   'boolean',  0, 0, NULL, 130);

INSERT IGNORE INTO `homelog_module_template`
    (`module_key`, `name`, `module_type`, `is_enable`, `show_in_home`, `sort_order`, `config_json`)
VALUES ('sidejob', '副业', 1, 1, 1, 50, NULL);

INSERT IGNORE INTO `homelog_field_template`
    (`module_key`, `field_key`, `field_label`, `field_type`, `is_required`, `is_private`, `options_json`, `sort_order`)
VALUES
    ('sidejob', 'title',        '副业名称',   'text',     1, 0, NULL, 10),
    ('sidejob', 'category',     '副业类型',   'select',   0, 0,
        '[{"label":"写作","value":"writing"},{"label":"设计","value":"design"},{"label":"电商","value":"ecommerce"},{"label":"自媒体","value":"media"},{"label":"翻译","value":"translation"},{"label":"编程","value":"coding"},{"label":"直播","value":"live"},{"label":"其他","value":"other"}]', 20),
    ('sidejob', 'status',       '状态',       'select',   0, 0,
        '[{"label":"进行中","value":"active"},{"label":"暂停","value":"paused"},{"label":"已完成","value":"done"}]', 30),
    ('sidejob', 'start_date',   '开始日期',   'date',     0, 0, NULL, 40),
    ('sidejob', 'income',       '收入(元)',   'number',   0, 0, NULL, 50),
    ('sidejob', 'cost',         '支出(元)',   'number',   0, 0, NULL, 60),
    ('sidejob', 'settle_cycle', '结算周期',   'select',   0, 0,
        '[{"label":"单次","value":"one_time"},{"label":"日结","value":"daily"},{"label":"周结","value":"weekly"},{"label":"月结","value":"monthly"}]', 70),
    ('sidejob', 'client',       '客户/平台',  'text',     0, 0, NULL, 80),
    ('sidejob', 'owner_id',     '负责人',     'member',   0, 0, NULL, 90),
    ('sidejob', 'remark',       '备注',       'textarea', 0, 0, NULL, 100),
    ('sidejob', 'images',       '凭证截图',   'image',    0, 0, NULL, 110),
    ('sidejob', 'tags',         '标签',       'tag',      0, 0, NULL, 120),
    ('sidejob', 'is_private',   '是否私密',   'boolean',  0, 0, NULL, 130);


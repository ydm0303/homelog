-- ============================================================================
-- 家记 V9：删除 EAV 旧表（数据已在 V8 迁入 5 张实体表）
--   homelog_record / homelog_module / homelog_field 及 V4 的模块/字段模板表。
--   注意：执行前请确认 V8 迁移成功（新表行数与旧 record 中内置模块行数一致）。
-- ============================================================================

USE `homelog`;

DROP TABLE IF EXISTS `homelog_record`;
DROP TABLE IF EXISTS `homelog_module`;
DROP TABLE IF EXISTS `homelog_field`;
DROP TABLE IF EXISTS `homelog_module_template`;
DROP TABLE IF EXISTS `homelog_field_template`;
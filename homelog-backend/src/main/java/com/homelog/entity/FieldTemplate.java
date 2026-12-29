package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 内置字段模板表（设计文档 v1.2 §6.1 / 落地路线步 3）。
 *
 * <p>以 {@code moduleKey} 关联 {@link ModuleTemplate}，而非 module_id ——
 * 模板 id 与实例化后的模块 id 没有对应关系。本表为<b>只读</b>。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_field_template")
public class FieldTemplate {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属模板模块标识（按 moduleKey 关联，而非 module_id） */
    @TableField("module_key")
    private String moduleKey;

    /** 字段标识（英文，如 drug_name） */
    @TableField("field_key")
    private String fieldKey;

    /** 字段中文标签 */
    @TableField("field_label")
    private String fieldLabel;

    /** 字段类型：同 Field.fieldType 枚举 */
    @TableField("field_type")
    private String fieldType;

    /** 是否必填：1=是 0=否 */
    @TableField("is_required")
    private Integer isRequired;

    /** 管理档（owner/admin）专属可见：1=是 0=否 */
    @TableField("is_private")
    private Integer isPrivate;

    /** 单选/多选选项 JSON */
    @TableField("options_json")
    private String optionsJson;

    /** 字段排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（插入与更新时自动填充） */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 字段元数据表
 * 字段类型：text/textarea/number/date/image/member/select/multi_select/tag/boolean
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_field")
public class Field {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属模块ID */
    @TableField("module_id")
    private Long moduleId;

    /** 字段标识（英文，如 drug_name、expire_date，模块内唯一） */
    @TableField("field_key")
    private String fieldKey;

    /** 字段中文标签 */
    @TableField("field_label")
    private String fieldLabel;

    /** 字段类型：text/textarea/number/date/image/member/select/multi_select/tag/boolean */
    @TableField("field_type")
    private String fieldType;

    /** 是否必填：1=是 0=否 */
    @TableField("is_required")
    private Integer isRequired;

    /** 管理档（owner/admin）专属可见：1=是 0=否 */
    @TableField("is_private")
    private Integer isPrivate;

    /** 单选/多选选项 JSON，格式：[{"label":"高","value":"high"},...] */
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

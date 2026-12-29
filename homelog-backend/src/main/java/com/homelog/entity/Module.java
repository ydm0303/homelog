package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 模块表
 * 模块类型：1=内置预制 2=自定义表单
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_module")
public class Module {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属空间ID */
    @TableField("space_id")
    private Long spaceId;

    /** 模块稳定标识（drug=药品 todo=待办 note=相册 idoc=证件，空间内唯一） */
    @TableField("module_key")
    private String moduleKey;

    /** 显示名称（管理员可改别名） */
    @TableField("name")
    private String name;

    /** 模块类型：1=内置预制 2=自定义表单 */
    @TableField("module_type")
    private Integer moduleType;

    /** 是否启用：1=启用 0=禁用（数据保留） */
    @TableField("is_enable")
    private Integer isEnable;

    /** 是否在首页看板展示：1=是 0=否 */
    @TableField("show_in_home")
    private Integer showInHome;

    /** 菜单排序，越小越靠前 */
    @TableField("sort_order")
    private Integer sortOrder;

    /** 模块级扩展配置(JSON) */
    @TableField("config_json")
    private String configJson;

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（插入与更新时自动填充） */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

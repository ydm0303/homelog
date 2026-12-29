package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 内置模块模板表（设计文档 v1.2 §6.1 / 落地路线步 3）。
 *
 * <p>新空间创建时按本表实例化内置模块，使模板与任何真实空间解耦：
 * 某家庭把「药品档案」改名或禁用，不会影响后来者拿到的默认模块。
 * 本表为<b>只读</b>，业务侧不提供增删改接口。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_module_template")
public class ModuleTemplate {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 模块稳定标识（drug/todo/note/idoc） */
    @TableField("module_key")
    private String moduleKey;

    /** 默认显示名称 */
    @TableField("name")
    private String name;

    /** 模块类型：内置预制=1 */
    @TableField("module_type")
    private Integer moduleType;

    /** 新空间内是否默认启用 */
    @TableField("is_enable")
    private Integer isEnable;

    /** 是否默认在首页看板展示 */
    @TableField("show_in_home")
    private Integer showInHome;

    /** 默认菜单排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    /** 默认模块级扩展配置(JSON) */
    @TableField("config_json")
    private String configJson;

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（插入与更新时自动填充） */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

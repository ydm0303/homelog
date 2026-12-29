package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 通用记录表 (EAV + JSON)
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_record")
public class Record {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属空间ID */
    @TableField("space_id")
    private Long spaceId;

    /** 所属模块ID */
    @TableField("module_id")
    private Long moduleId;

    /** 记录标题（搜索/列表展示用） */
    @TableField("title")
    private String title;

    /** 创建者用户ID */
    @TableField("creator_id")
    private Long creatorId;

    /** 记录级私密：1=仅管理员可见 0=按权限可见 */
    @TableField("is_private")
    private Integer isPrivate;

    /** 标签，逗号分隔 */
    @TableField("tags")
    private String tags;

    /** 提醒日期（药品到期/待办截止/证件到期） */
    @TableField("remind_date")
    private LocalDate remindDate;

    /** 字段值存储 {fieldKey: value}（EAV+JSON 核心存储） */
    @TableField("data_json")
    private String dataJson;

    /** 图片URL数组（相对路径：/uploads/{moduleKey}/{recordId}/xxx.jpg） */
    @TableField("images_json")
    private String imagesJson;

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（插入与更新时自动填充） */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

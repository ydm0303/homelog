package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 模块记录实体基类（去 EAV 化后的公共列）。
 *
 * <p>5 张实体表（homelog_drug/todo/note/idoc/sidejob）共享同一组公共列；
 * 模块特有字段在各自子类中声明。刻意不加 {@code @Accessors(chain=true)}：
 * 继承链上跨层链式调用（基类 setter 返回基类类型再调子类 setter）无法编译，
 * 统一使用普通 setter。
 */
@Data
@EqualsAndHashCode(callSuper = false)
public abstract class BaseRecord {

    /** 主键ID（V8 迁移沿用原 homelog_record.id，保证图片路径/消息引用有效） */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属空间ID */
    @TableField("space_id")
    private Long spaceId;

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

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（插入与更新时自动填充） */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
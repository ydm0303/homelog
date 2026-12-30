package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 消息中心表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_message")
public class Message {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属空间ID */
    @TableField("space_id")
    private Long spaceId;

    /** 接收人用户ID */
    @TableField("user_id")
    private Long userId;

    /** 类型：record=记录相关 remind=提醒 family_invitation=入家邀请 family_result=邀请回执 */
    @TableField("type")
    private String type;

    /** 关联记录ID */
    @TableField("record_id")
    private Long recordId;

    /** 关联记录所属模块 key（去 EAV 化后消息不再反查 record 定位模块） */
    @TableField("module_key")
    private String moduleKey;

    /** 业务引用ID：family_invitation/family_result 类消息指向 homelog_invitation.id */
    @TableField("ref_id")
    private Long refId;

    /** 消息内容 */
    @TableField("content")
    private String content;

    /** 是否已读：1=已读 0=未读 */
    @TableField("is_read")
    private Integer isRead;

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}

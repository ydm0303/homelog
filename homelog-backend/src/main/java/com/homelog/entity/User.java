package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 用户表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("homelog_user")
public class User {

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 登录名（全局唯一；含 @ 时按邮箱标识处理） */
    @TableField("username")
    private String username;

    /** BCrypt 加密后的密码 */
    @TableField("password")
    private String password;

    /** 邮箱（接收提醒邮件，也可作为登录标识） */
    @TableField("email")
    private String email;

    /** 昵称/显示名 */
    @TableField("nick_name")
    private String nickName;

    /** 头像相对路径 */
    @TableField("avatar")
    private String avatar;

    /** 创建时间（插入时自动填充） */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（插入与更新时自动填充） */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}

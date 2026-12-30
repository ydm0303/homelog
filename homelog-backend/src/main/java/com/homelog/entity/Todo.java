package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 家庭待办（对应表 homelog_todo）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("homelog_todo")
public class Todo extends BaseRecord {

    /** 截止日期 */
    private LocalDate dueDate;

    /** 分配给（成员用户ID） */
    private Long assigneeId;

    /** 优先级：high/medium/low */
    private String priority;

    /** 循环规则 */
    private String repeatRule;

    /** 备注 */
    private String remark;

    /** 已完成：1=是 0=否 */
    private Integer checked;
}
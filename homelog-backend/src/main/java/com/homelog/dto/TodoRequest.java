package com.homelog.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.time.LocalDate;

/**
 * 家庭待办 创建/更新请求（扁平字段，更新时 id 必填）
 */
@Data
public class TodoRequest {

    /** 更新时必填 */
    private Long id;

    @NotBlank(message = "必填字段缺失: 标题")
    private String title;

    private LocalDate dueDate;
    private Long assigneeId;
    private String priority;
    private String repeatRule;
    private String remark;

    /** 已完成：true=是 false=否 */
    private Boolean checked;

    private String tags;
    private Integer isPrivate;
    private LocalDate remindDate;
}
package com.homelog.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 家庭待办 VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TodoVO extends BaseRecordVO {

    private LocalDate dueDate;
    private Long assigneeId;
    private String priority;
    private String repeatRule;
    private String remark;
    private Boolean checked;
}
package com.homelog.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.List;

/**
 * 证件档案 VO
 *
 * <p>docNumber 为私密字段：非管理员视角下由服务层置 null。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class IdocVO extends BaseRecordVO {

    private String docType;
    private String docNumber;
    private Long holderId;
    private LocalDate issueDate;
    private LocalDate expireDate;
    private String issueAuthority;
    private String remark;
    private List<String> images;
}
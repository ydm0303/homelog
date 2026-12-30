package com.homelog.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * 证件档案 创建/更新请求（扁平字段，更新时 id 必填）
 */
@Data
public class IdocRequest {

    /** 更新时必填 */
    private Long id;

    @NotBlank(message = "必填字段缺失: 证件类型")
    private String docType;

    @NotBlank(message = "必填字段缺失: 证件号")
    private String docNumber;

    @NotNull(message = "必填字段缺失: 持有人")
    private Long holderId;

    private LocalDate issueDate;

    /** 有效期（可选；未传 remindDate 时作为提醒日期回退） */
    private LocalDate expireDate;

    private String issueAuthority;
    private String remark;

    /** 扫描件相对路径数组；更新时未传（null）不覆盖已有图片 */
    private List<String> images;

    /** 标题（证件模块一般不传） */
    private String title;

    private String tags;
    private Integer isPrivate;
    private LocalDate remindDate;
}
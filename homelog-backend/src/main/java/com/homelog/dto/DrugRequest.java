package com.homelog.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 药品档案 创建/更新请求（扁平字段，更新时 id 必填）
 */
@Data
public class DrugRequest {

    /** 更新时必填 */
    private Long id;

    @NotBlank(message = "必填字段缺失: 药品名")
    private String drugName;

    @NotNull(message = "必填字段缺失: 有效期")
    private LocalDate expireDate;

    private String location;
    private String usageDosage;
    private String indications;
    private String contraindication;
    private LocalDate purchaseDate;
    private Integer quantity;
    private String unit;
    private Integer minStock;
    private Long memberId;

    /** 标签，逗号分隔 */
    private String tags;

    /** 记录级私密：1=仅管理员可见 0=按权限可见 */
    private Integer isPrivate;

    /** 提醒日期（可选；未传时默认取有效期） */
    private LocalDate remindDate;
}
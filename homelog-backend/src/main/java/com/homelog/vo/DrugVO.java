package com.homelog.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 药品档案 VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DrugVO extends BaseRecordVO {

    private String drugName;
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
}
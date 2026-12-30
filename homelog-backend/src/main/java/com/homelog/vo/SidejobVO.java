package com.homelog.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 副业 VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SidejobVO extends BaseRecordVO {

    private String category;
    private String status;
    private LocalDate startDate;
    private BigDecimal income;
    private BigDecimal cost;
    private String settleCycle;
    private String client;
    private Long ownerId;
    private String remark;
    private List<String> images;
}
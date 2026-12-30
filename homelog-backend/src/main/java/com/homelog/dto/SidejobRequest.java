package com.homelog.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 副业 创建/更新请求（扁平字段，更新时 id 必填）
 */
@Data
public class SidejobRequest {

    /** 更新时必填 */
    private Long id;

    @NotBlank(message = "必填字段缺失: 副业名称")
    private String title;

    private String category;
    private String status;
    private LocalDate startDate;
    private BigDecimal income;
    private BigDecimal cost;
    private String settleCycle;
    private String client;
    private Long ownerId;
    private String remark;

    /** 凭证截图相对路径数组；更新时未传（null）不覆盖已有图片 */
    private List<String> images;

    private String tags;
    private Integer isPrivate;
    private LocalDate remindDate;
}
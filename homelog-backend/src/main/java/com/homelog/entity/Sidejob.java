package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 副业（对应表 homelog_sidejob）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "homelog_sidejob", autoResultMap = true)
public class Sidejob extends BaseRecord {

    /** 副业类型：writing/design/ecommerce/media/translation/coding/live/other */
    private String category;

    /** 状态：active/paused/done */
    private String status;

    /** 开始日期 */
    private LocalDate startDate;

    /** 收入(元) */
    private BigDecimal income;

    /** 支出(元) */
    private BigDecimal cost;

    /** 结算周期：one_time/daily/weekly/monthly */
    private String settleCycle;

    /** 客户/平台 */
    private String client;

    /** 负责人（成员用户ID） */
    private Long ownerId;

    /** 备注 */
    private String remark;

    /** 凭证截图相对路径数组（/uploads/sidejob/{recordId}/...） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> images;
}
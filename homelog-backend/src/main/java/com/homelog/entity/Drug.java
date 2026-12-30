package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 药品档案（对应表 homelog_drug）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("homelog_drug")
public class Drug extends BaseRecord {

    /** 药品名 */
    private String drugName;

    /** 有效期 */
    private LocalDate expireDate;

    /** 存放位置 */
    private String location;

    /** 用法用量 */
    private String usageDosage;

    /** 适用症状 */
    private String indications;

    /** 禁忌 */
    private String contraindication;

    /** 购买日期 */
    private LocalDate purchaseDate;

    /** 剩余数量 */
    private Integer quantity;

    /** 单位（盒/瓶/袋/支/粒/贴） */
    private String unit;

    /** 最低库存 */
    private Integer minStock;

    /** 绑定成员用户ID */
    private Long memberId;
}
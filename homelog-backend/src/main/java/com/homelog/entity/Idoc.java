package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.List;

/**
 * 证件档案（对应表 homelog_idoc）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "homelog_idoc", autoResultMap = true)
public class Idoc extends BaseRecord {

    /** 证件类型：id_card/passport/driver_license/medical_insurance/policy/other */
    private String docType;

    /** 证件号（私密字段：非管理员 VO 中剔除） */
    private String docNumber;

    /** 持有人（成员用户ID） */
    private Long holderId;

    /** 签发日期 */
    private LocalDate issueDate;

    /** 有效期 */
    private LocalDate expireDate;

    /** 发证机关 */
    private String issueAuthority;

    /** 备注 */
    private String remark;

    /** 扫描件相对路径数组（/uploads/idoc/{recordId}/...） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> images;
}
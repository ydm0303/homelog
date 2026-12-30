package com.homelog.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.List;

/**
 * 生活记事相册（对应表 homelog_note）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "homelog_note", autoResultMap = true)
public class Note extends BaseRecord {

    /** 内容 */
    private String content;

    /** 图片相对路径数组（/uploads/note/{recordId}/...） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> images;

    /** 拍摄日期 */
    private LocalDate shootDate;

    /** 地点 */
    private String location;
}
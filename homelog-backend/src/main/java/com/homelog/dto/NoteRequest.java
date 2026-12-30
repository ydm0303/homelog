package com.homelog.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.List;

/**
 * 生活记事相册 创建/更新请求（扁平字段，更新时 id 必填）
 */
@Data
public class NoteRequest {

    /** 更新时必填 */
    private Long id;

    @NotBlank(message = "必填字段缺失: 标题")
    private String title;

    private String content;

    /** 图片相对路径数组；更新时未传（null）不覆盖已有图片 */
    private List<String> images;

    private LocalDate shootDate;
    private String location;

    private String tags;
    private Integer isPrivate;
    private LocalDate remindDate;
}
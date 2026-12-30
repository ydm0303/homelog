package com.homelog.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 全局搜索结果 VO（去 EAV 化后：扁平字段 + 高亮片段，不再返回 dataJson）
 */
@Data
@Accessors(chain = true)
public class SearchResultVO {

    private Long id;
    private String moduleKey;
    private String moduleName;
    private String title;
    private Long creatorId;
    private String creatorName;
    private Integer isPrivate;
    private String tags;
    private String remindDate;
    private String highlightSnippet;
    private LocalDateTime createdAt;
}
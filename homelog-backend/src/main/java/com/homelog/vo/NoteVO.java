package com.homelog.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.List;

/**
 * 生活记事相册 VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NoteVO extends BaseRecordVO {

    private String content;
    private List<String> images;
    private LocalDate shootDate;
    private String location;
}
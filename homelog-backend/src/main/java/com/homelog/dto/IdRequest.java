package com.homelog.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 通用删除请求（{id}）
 */
@Data
public class IdRequest {

    @NotNull(message = "记录ID不能为空")
    private Long id;
}
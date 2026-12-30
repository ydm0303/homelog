package com.homelog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.homelog.entity.Todo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 家庭待办 Mapper
 */
@Mapper
public interface TodoMapper extends BaseMapper<Todo> {
}
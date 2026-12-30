package com.homelog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.homelog.entity.Drug;
import org.apache.ibatis.annotations.Mapper;

/**
 * 药品档案 Mapper
 */
@Mapper
public interface DrugMapper extends BaseMapper<Drug> {
}
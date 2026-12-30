package com.homelog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.homelog.entity.Note;
import org.apache.ibatis.annotations.Mapper;

/**
 * 生活记事相册 Mapper
 */
@Mapper
public interface NoteMapper extends BaseMapper<Note> {
}
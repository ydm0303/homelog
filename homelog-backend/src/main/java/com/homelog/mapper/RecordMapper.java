package com.homelog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.homelog.entity.Record;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 记录 Mapper
 */
@Mapper
public interface RecordMapper extends BaseMapper<Record> {

    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} AND module_id = #{moduleId} ORDER BY created_at DESC")
    List<Record> selectBySpaceAndModule(@Param("spaceId") Long spaceId, @Param("moduleId") Long moduleId);

    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} ORDER BY created_at DESC")
    List<Record> selectBySpaceId(@Param("spaceId") Long spaceId);

    /** 某成员在某空间创建的全部记录（移除成员时连带清理用，设计文档 v1.2 §6.7） */
    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} AND creator_id = #{creatorId} ORDER BY id")
    List<Record> selectBySpaceAndCreator(@Param("spaceId") Long spaceId, @Param("creatorId") Long creatorId);

    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} AND module_id = #{moduleId} AND id = #{id}")
    Record selectByIdAndSpaceAndModule(@Param("spaceId") Long spaceId, @Param("moduleId") Long moduleId, @Param("id") Long id);

    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} AND remind_date = #{date} ORDER BY remind_date")
    List<Record> selectDueRecords(@Param("spaceId") Long spaceId, @Param("date") String date);

    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} AND title LIKE CONCAT('%', #{keyword}, '%') ORDER BY created_at DESC")
    List<Record> searchByKeyword(@Param("spaceId") Long spaceId, @Param("keyword") String keyword);

    /**
     * 全局搜索（跨模块）
     * 隐私过滤：非管理员只能看到公共记录或自己创建的记录
     */
    @Select("SELECT * FROM homelog_record WHERE space_id = #{spaceId} " +
            "AND (#{moduleId} IS NULL OR module_id = #{moduleId}) " +
            "AND (#{keyword} IS NULL OR #{keyword} = '' OR title LIKE CONCAT('%', #{keyword}, '%') OR data_json LIKE CONCAT('%', #{keyword}, '%') OR tags LIKE CONCAT('%', #{keyword}, '%')) " +
            "AND (#{tag} IS NULL OR #{tag} = '' OR tags LIKE CONCAT('%', #{tag}, '%')) " +
            "AND (#{startDate} IS NULL OR #{startDate} = '' OR remind_date >= #{startDate}) " +
            "AND (#{endDate} IS NULL OR #{endDate} = '' OR remind_date <= #{endDate}) " +
            "AND (#{isAdmin} = 1 OR is_private = 0 OR creator_id = #{userId}) " +
            "ORDER BY created_at DESC LIMIT #{offset}, #{size}")
    List<Record> searchGlobal(
            @Param("spaceId") Long spaceId,
            @Param("moduleId") Long moduleId,
            @Param("keyword") String keyword,
            @Param("tag") String tag,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate,
            @Param("isAdmin") Integer isAdmin,
            @Param("userId") Long userId,
            @Param("offset") int offset,
            @Param("size") int size
    );

    /**
     * 全局搜索总数（隐私条件与 searchGlobal 保持一致）
     */
    @Select("SELECT COUNT(*) FROM homelog_record WHERE space_id = #{spaceId} " +
            "AND (#{moduleId} IS NULL OR module_id = #{moduleId}) " +
            "AND (#{keyword} IS NULL OR #{keyword} = '' OR title LIKE CONCAT('%', #{keyword}, '%') OR data_json LIKE CONCAT('%', #{keyword}, '%') OR tags LIKE CONCAT('%', #{keyword}, '%')) " +
            "AND (#{tag} IS NULL OR #{tag} = '' OR tags LIKE CONCAT('%', #{tag}, '%')) " +
            "AND (#{startDate} IS NULL OR #{startDate} = '' OR remind_date >= #{startDate}) " +
            "AND (#{endDate} IS NULL OR #{endDate} = '' OR remind_date <= #{endDate}) " +
            "AND (#{isAdmin} = 1 OR is_private = 0 OR creator_id = #{userId})")
    Integer countSearchGlobal(
            @Param("spaceId") Long spaceId,
            @Param("moduleId") Long moduleId,
            @Param("keyword") String keyword,
            @Param("tag") String tag,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate,
            @Param("isAdmin") Integer isAdmin,
            @Param("userId") Long userId
    );
}
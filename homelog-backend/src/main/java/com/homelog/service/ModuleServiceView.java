package com.homelog.service;

import com.homelog.entity.BaseRecord;
import com.homelog.vo.BaseRecordVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 模块服务聚合视图接口（去 EAV 化后的"5 个模块"统一抽象）。
 *
 * <p>供跨模块场景使用：全局搜索、首页聚合、到期提醒、成员移除清理、模块注册表。
 * 只暴露<b>读侧聚合</b>能力；类型化的 CRUD 走各具体服务（DrugService 等）。
 */
public interface ModuleServiceView {

    /** 模块稳定标识：drug/todo/note/idoc/sidejob */
    String moduleKey();

    /** 模块显示名（硬编码） */
    String moduleName();

    /** 空间内当前 viewer 可见的全部实体（created_at DESC） */
    List<BaseRecord> visibleEntities(Long spaceId, Integer role, Long currentUserId);

    /** 空间内当前 viewer 可见记录转 VO（含 creatorName；私密字段按角色剔除） */
    List<BaseRecordVO> visibleVOs(Long spaceId, Integer role, Long currentUserId);

    /** 空间内当前 viewer 可见记录数 */
    long countVisible(Long spaceId, Integer role, Long currentUserId);

    /** 到期扫描：space 内 remind_date = date 的实体 */
    List<BaseRecord> dueEntities(Long spaceId, LocalDate date);

    /** 关键词检索文本（title/tags 之外的模块特有文本列拼接） */
    String keywordTextOf(BaseRecord record);

    /** 单条实体 → 公开 VO（creatorName 自解析；私密字段按 viewerRole 剔除） */
    BaseRecordVO toPublicVO(BaseRecord record, Integer viewerRole);

    /** 删除某成员在某空间创建的全部记录，返回被删实体（调用方据此清理图片目录） */
    List<BaseRecord> deleteByCreator(Long spaceId, Long userId);

    /** 按 ID 取记录标题（跨表标题解析用；不存在/跨空间返回 null） */
    String titleOf(Long spaceId, Long recordId);
}
package com.homelog.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.homelog.entity.BaseRecord;
import com.homelog.entity.SpaceMember;
import com.homelog.entity.User;
import com.homelog.mapper.SpaceMemberMapper;
import com.homelog.mapper.UserMapper;
import com.homelog.security.CurrentUserService;
import com.homelog.security.Role;
import com.homelog.vo.BaseRecordVO;
import com.homelog.vo.PageResult;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 模块记录服务基类（去 EAV 化后的通用 CRUD/过滤/隐私逻辑）。
 *
 * <p>5 个模块服务继承本类，只需实现：moduleKey/moduleName、toVO、keywordTextOf
 * 以及类型化的 create/update/delete（请求 DTO 各模块不同，故不在基类泛型化）。
 *
 * <p>权限与隐私语义与原 RecordService（EAV 版）完全一致：
 * <ul>
 *   <li>查看：管理员可见全部；非管理员不可见 is_private=1 的记录；</li>
 *   <li>写：canWrite（owner/admin/member）；member 只能改自己创建的；</li>
 *   <li>删：仅 owner/admin。</li>
 * </ul>
 */
@Slf4j
public abstract class BaseModuleService<E extends BaseRecord, V extends BaseRecordVO> implements ModuleServiceView {

    protected final BaseMapper<E> mapper;
    protected final SpaceMemberMapper spaceMemberMapper;
    protected final UserMapper userMapper;
    protected final CurrentUserService currentUserService;

    protected BaseModuleService(BaseMapper<E> mapper,
                                SpaceMemberMapper spaceMemberMapper,
                                UserMapper userMapper,
                                CurrentUserService currentUserService) {
        this.mapper = mapper;
        this.spaceMemberMapper = spaceMemberMapper;
        this.userMapper = userMapper;
        this.currentUserService = currentUserService;
    }

    // ------------------------------------------------------------------
    // 子类实现
    // ------------------------------------------------------------------

    /** 实体 → VO（creatorName 已解析；viewerRole 用于私密字段剔除） */
    protected abstract V toVO(E record, String creatorName, Integer viewerRole);

    /** 关键词检索文本（模块特有文本列拼接，title/tags 由基类另外匹配）。
     *  命名避开接口的 keywordTextOf(BaseRecord)，防止泛型擦除冲突。 */
    public abstract String keywordText(E record);

    // ------------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------------

    /** 空间内全部实体（created_at DESC，不做隐私过滤） */
    public List<E> selectAllBySpace(Long spaceId) {
        QueryWrapper<E> wrapper = new QueryWrapper<>();
        wrapper.eq("space_id", spaceId).orderByDesc("created_at");
        return mapper.selectList(wrapper);
    }

    /**
     * 列表查询（过滤语义与原 EAV 版 RecordService.list 一致：
     * keyword=标题/标签/模块文本列；startDate/endDate 按创建时间；creator 按昵称模糊）。
     */
    public PageResult<V> list(Integer page, Integer size,
                              String keyword, String tag,
                              String startDate, String endDate,
                              String creator, Boolean privateOnly) {
        Long spaceId = currentUserService.getCurrentSpaceId();
        if (spaceId == null) {
            return new PageResult<>(new ArrayList<>(), 0, safePage(page), safeSize(size));
        }
        Integer role = currentUserService.getCurrentRole();
        Long currentUserId = currentUserService.getCurrentUserId();

        List<E> records = selectAllBySpace(spaceId);

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            records = records.stream()
                    .filter(r -> matchesKeyword(r, kw))
                    .collect(Collectors.toList());
        }

        if (tag != null && !tag.trim().isEmpty()) {
            String tagValue = tag.trim();
            records = records.stream()
                    .filter(r -> r.getTags() != null && r.getTags().contains(tagValue))
                    .collect(Collectors.toList());
        }

        if (startDate != null && !startDate.trim().isEmpty()) {
            LocalDate start = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            records = records.stream()
                    .filter(r -> r.getCreatedAt() != null && !r.getCreatedAt().toLocalDate().isBefore(start))
                    .collect(Collectors.toList());
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            LocalDate end = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            records = records.stream()
                    .filter(r -> r.getCreatedAt() != null && !r.getCreatedAt().toLocalDate().isAfter(end))
                    .collect(Collectors.toList());
        }

        Map<Long, String> userNameMap = loadSpaceUserMap(spaceId);
        if (creator != null && !creator.trim().isEmpty()) {
            String creatorKeyword = creator.trim().toLowerCase();
            records = records.stream()
                    .filter(r -> {
                        String name = userNameMap.get(r.getCreatorId());
                        return name != null && name.toLowerCase().contains(creatorKeyword);
                    })
                    .collect(Collectors.toList());
        }

        if (Boolean.TRUE.equals(privateOnly)) {
            if (!Role.canSeePrivate(role)) {
                return new PageResult<>(new ArrayList<>(), 0, safePage(page), safeSize(size));
            }
            records = records.stream()
                    .filter(r -> r.getIsPrivate() != null && r.getIsPrivate() == 1)
                    .collect(Collectors.toList());
        }

        records = records.stream()
                .filter(r -> canView(r, role, currentUserId))
                .collect(Collectors.toList());

        long total = records.size();
        int safeP = safePage(page);
        int safeS = safeSize(size);
        int start = (safeP - 1) * safeS;
        if (start >= records.size()) {
            return new PageResult<>(new ArrayList<>(), total, safeP, safeS);
        }
        int end = Math.min(start + safeS, records.size());

        List<V> data = records.subList(start, end).stream()
                .map(r -> toVO(r, userNameMap.get(r.getCreatorId()), role))
                .collect(Collectors.toList());
        return new PageResult<>(data, total, safeP, safeS);
    }

    /** 详情：不存在/跨空间/无权限 → null */
    public V detail(Long recordId) {
        Long spaceId = currentUserService.getCurrentSpaceId();
        if (spaceId == null || recordId == null) {
            return null;
        }
        Integer role = currentUserService.getCurrentRole();
        Long currentUserId = currentUserService.getCurrentUserId();

        E record = mapper.selectById(recordId);
        if (record == null || !spaceId.equals(record.getSpaceId())) {
            return null;
        }
        if (!canView(record, role, currentUserId)) {
            return null;
        }
        return toVO(record, resolveCreatorName(spaceId, record.getCreatorId()), role);
    }

    /** 标签聚合（可见记录，去重排序） */
    public List<String> tags() {
        Long spaceId = currentUserService.getCurrentSpaceId();
        if (spaceId == null) {
            return new ArrayList<>();
        }
        Integer role = currentUserService.getCurrentRole();
        Long currentUserId = currentUserService.getCurrentUserId();

        Set<String> tags = new TreeSet<>();
        for (E record : selectAllBySpace(spaceId)) {
            if (!canView(record, role, currentUserId)) continue;
            if (record.getTags() == null || record.getTags().trim().isEmpty()) continue;
            for (String tag : record.getTags().split("[,，]")) {
                String trimmed = tag.trim();
                if (!trimmed.isEmpty()) {
                    tags.add(trimmed);
                }
            }
        }
        return new ArrayList<>(tags);
    }

    // ------------------------------------------------------------------
    // ModuleServiceView 聚合实现
    // ------------------------------------------------------------------

    @Override
    public List<BaseRecord> visibleEntities(Long spaceId, Integer role, Long currentUserId) {
        List<BaseRecord> visible = new ArrayList<>();
        for (E r : selectAllBySpace(spaceId)) {
            if (canView(r, role, currentUserId)) {
                visible.add(r);
            }
        }
        return visible;
    }

    @Override
    public List<BaseRecordVO> visibleVOs(Long spaceId, Integer role, Long currentUserId) {
        Map<Long, String> userNameMap = loadSpaceUserMap(spaceId);
        List<BaseRecordVO> vos = new ArrayList<>();
        for (E r : selectAllBySpace(spaceId)) {
            if (canView(r, role, currentUserId)) {
                vos.add(toVO(r, userNameMap.get(r.getCreatorId()), role));
            }
        }
        return vos;
    }

    @Override
    public long countVisible(Long spaceId, Integer role, Long currentUserId) {
        return visibleEntities(spaceId, role, currentUserId).size();
    }

    @Override
    public List<BaseRecord> dueEntities(Long spaceId, LocalDate date) {
        QueryWrapper<E> wrapper = new QueryWrapper<>();
        wrapper.eq("space_id", spaceId).eq("remind_date", date);
        List<BaseRecord> due = new ArrayList<>();
        due.addAll(mapper.selectList(wrapper));
        return due;
    }

    @Override
    public String keywordTextOf(BaseRecord record) {
        return keywordText(castEntity(record));
    }

    @Override
    public BaseRecordVO toPublicVO(BaseRecord record, Integer viewerRole) {
        E entity = castEntity(record);
        return toVO(entity, resolveCreatorName(entity.getSpaceId(), entity.getCreatorId()), viewerRole);
    }

    @Override
    public List<BaseRecord> deleteByCreator(Long spaceId, Long userId) {
        QueryWrapper<E> wrapper = new QueryWrapper<>();
        wrapper.eq("space_id", spaceId).eq("creator_id", userId);
        List<E> records = mapper.selectList(wrapper);
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(BaseRecord::getId).collect(Collectors.toList());
            mapper.deleteBatchIds(ids);
        }
        return new ArrayList<>(records);
    }

    @Override
    public String titleOf(Long spaceId, Long recordId) {
        if (spaceId == null || recordId == null) {
            return null;
        }
        E record = mapper.selectById(recordId);
        if (record == null || !spaceId.equals(record.getSpaceId())) {
            return null;
        }
        return record.getTitle();
    }

    @SuppressWarnings("unchecked")
    private E castEntity(BaseRecord record) {
        return (E) record;
    }

    // ------------------------------------------------------------------
    // 权限与公共工具
    // ------------------------------------------------------------------

    /** 写权限检查（只读拒绝） */
    protected void requireWrite(String action) {
        Integer role = currentUserService.getCurrentRole();
        if (!Role.canWrite(role)) {
            throw new RuntimeException("只读权限，无法" + action);
        }
    }

    /** 更新前置检查：存在性 + 写权限 + member 只能改自己的 */
    protected E requireEditable(Long recordId, Long spaceId) {
        Long currentUserId = currentUserService.getCurrentUserId();
        Integer role = currentUserService.getCurrentRole();
        E record = mapper.selectById(recordId);
        if (record == null || !spaceId.equals(record.getSpaceId())) {
            throw new RuntimeException("记录不存在");
        }
        if (Role.ownContentOnly(role) && !record.getCreatorId().equals(currentUserId)) {
            throw new RuntimeException("只能修改自己创建的记录");
        }
        return record;
    }

    /** 删除前置检查（仅 owner/admin） */
    protected void requireDeletable(Long recordId, Long spaceId) {
        Integer role = currentUserService.getCurrentRole();
        Long currentUserId = currentUserService.getCurrentUserId();
        if (!Role.canDelete(role)) {
            throw new RuntimeException("仅管理员可删除记录");
        }
        E record = mapper.selectById(recordId);
        if (record == null || !spaceId.equals(record.getSpaceId())) {
            throw new RuntimeException("记录不存在");
        }
        log.debug("删除权限校验通过：recordId={}, userId={}", recordId, currentUserId);
    }

    /** 记录可见性（与原 RecordService.canViewRecord 一致） */
    protected boolean canView(E record, Integer role, Long currentUserId) {
        if (Role.canSeePrivate(role)) return true;
        if (record.getIsPrivate() != null && record.getIsPrivate() == 1) return false;
        return true;
    }

    protected Map<Long, String> loadSpaceUserMap(Long spaceId) {
        Map<Long, String> map = new HashMap<>();
        List<SpaceMember> members = spaceMemberMapper.selectBySpaceId(spaceId);
        if (members == null) {
            return map;
        }
        for (SpaceMember member : members) {
            User user = userMapper.selectById(member.getUserId());
            if (user != null) {
                map.put(user.getId(), displayName(user));
            }
        }
        return map;
    }

    protected String resolveCreatorName(Long spaceId, Long creatorId) {
        String name = loadSpaceUserMap(spaceId).get(creatorId);
        if (name == null) {
            User creator = userMapper.selectById(creatorId);
            name = creator != null ? displayName(creator) : "用户";
        }
        return name;
    }

    protected static String displayName(User user) {
        return user.getNickName() != null && !user.getNickName().trim().isEmpty()
                ? user.getNickName() : user.getUsername();
    }

    private boolean matchesKeyword(E record, String keyword) {
        if (record.getTitle() != null && record.getTitle().contains(keyword)) return true;
        if (record.getTags() != null && record.getTags().contains(keyword)) return true;
        String text = keywordText(record);
        return text != null && text.contains(keyword);
    }

    private static int safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private static int safeSize(Integer size) {
        return size == null || size < 1 ? 20 : size;
    }
}

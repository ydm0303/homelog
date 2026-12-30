package com.homelog.service;

import com.homelog.dto.SearchRequest;
import com.homelog.entity.BaseRecord;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.BaseRecordVO;
import com.homelog.vo.SearchResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 全局搜索服务（去 EAV 化：跨 5 张实体表内存聚合）。
 *
 * <p>过滤语义与原 searchGlobal SQL 保持一致：
 * keyword 匹配 标题/标签/模块文本列；tag 匹配标签；startDate/endDate 按提醒日期；
 * 隐私：非管理员只见公共记录（is_private=0）——visibleEntities 已实现该过滤。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {

    private final ModuleRegistry moduleRegistry;
    private final CurrentUserService currentUserService;

    /**
     * 全局搜索（分页）
     */
    public List<SearchResultVO> search(SearchRequest request) {
        List<SearchResultVO> all = collect(request);
        int page = request.getPage() == null || request.getPage() < 1 ? 1 : request.getPage();
        int size = request.getSize() == null || request.getSize() < 1 ? 20 : request.getSize();
        int offset = (page - 1) * size;
        if (offset >= all.size()) {
            return new ArrayList<>();
        }
        int end = Math.min(offset + size, all.size());
        return new ArrayList<>(all.subList(offset, end));
    }

    /**
     * 搜索总数
     */
    public long count(SearchRequest request) {
        return collect(request).size();
    }

    private List<SearchResultVO> collect(SearchRequest request) {
        Long spaceId = currentUserService.getCurrentSpaceId();
        if (spaceId == null) {
            return new ArrayList<>();
        }
        Integer role = currentUserService.getCurrentRole();
        Long currentUserId = currentUserService.getCurrentUserId();

        String keyword = request.getQ() != null ? request.getQ().trim() : null;
        String tag = request.getTag() != null ? request.getTag().trim() : null;
        String moduleKey = request.getModuleKey() != null ? request.getModuleKey().trim() : null;
        LocalDate startDate = parseDate(request.getStartDate());
        LocalDate endDate = parseDate(request.getEndDate());

        List<SearchResultVO> merged = new ArrayList<>();
        for (ModuleServiceView view : moduleRegistry.all()) {
            if (moduleKey != null && !moduleKey.isEmpty() && !moduleKey.equals(view.moduleKey())) {
                continue;
            }
            for (BaseRecord record : view.visibleEntities(spaceId, role, currentUserId)) {
                if (!matches(record, view, keyword, tag, startDate, endDate)) {
                    continue;
                }
                merged.add(toSearchVO(view, record));
            }
        }

        merged.sort(Comparator.comparing(SearchResultVO::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));

        log.debug("Global search executed: spaceId={}, role={}, userId={}, keyword={}, moduleKey={}, matched={}",
                spaceId, role, currentUserId, keyword, moduleKey, merged.size());
        return merged;
    }

    private boolean matches(BaseRecord record, ModuleServiceView view,
                            String keyword, String tag,
                            LocalDate startDate, LocalDate endDate) {
        if (keyword != null && !keyword.isEmpty()) {
            boolean hit = (record.getTitle() != null && record.getTitle().contains(keyword))
                    || (record.getTags() != null && record.getTags().contains(keyword))
                    || contains(view.keywordTextOf(record), keyword);
            if (!hit) {
                return false;
            }
        }
        if (tag != null && !tag.isEmpty()) {
            if (record.getTags() == null || !record.getTags().contains(tag)) {
                return false;
            }
        }
        if (startDate != null && (record.getRemindDate() == null || record.getRemindDate().isBefore(startDate))) {
            return false;
        }
        if (endDate != null && (record.getRemindDate() == null || record.getRemindDate().isAfter(endDate))) {
            return false;
        }
        return true;
    }

    private SearchResultVO toSearchVO(ModuleServiceView view, BaseRecord record) {
        BaseRecordVO vo = view.toPublicVO(record, currentUserService.getCurrentRole());
        String snippet = view.keywordTextOf(record);
        if (snippet != null && snippet.length() > 200) {
            snippet = snippet.substring(0, 200) + "...";
        }
        return new SearchResultVO()
                .setId(vo.getId())
                .setModuleKey(vo.getModuleKey())
                .setModuleName(vo.getModuleName())
                .setTitle(vo.getTitle())
                .setCreatorId(vo.getCreatorId())
                .setCreatorName(vo.getCreatorName())
                .setIsPrivate(vo.getIsPrivate())
                .setTags(vo.getTags())
                .setRemindDate(vo.getRemindDate() != null ? vo.getRemindDate().toString() : null)
                .setHighlightSnippet(snippet)
                .setCreatedAt(vo.getCreatedAt());
    }

    private static boolean contains(String text, String keyword) {
        return text != null && text.contains(keyword);
    }

    private static LocalDate parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            return null;
        }
    }
}
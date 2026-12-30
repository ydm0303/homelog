package com.homelog.service;

import com.homelog.entity.BaseRecord;
import com.homelog.entity.Todo;
import com.homelog.security.CurrentUserService;
import com.homelog.vo.BaseRecordVO;
import com.homelog.vo.TodoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 首页聚合服务：模块计数、今日待办、即将到期、已逾期、最近记录。
 *
 * <p>去 EAV 化后跨 5 张实体表聚合；语义与原 RecordService.getDashboardSummary 一致：
 * todos=未勾选待办按创建时间倒序前 5；expiring=提醒日期在 [今天, 今天+30] 按提醒日期升序前 5；
 * overdue=提醒日期已过前 5；recent=全部可见记录按创建时间倒序前 8。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardService {

    private final ModuleRegistry moduleRegistry;
    private final TodoService todoService;
    private final CurrentUserService currentUserService;

    public Map<String, Object> getDashboardSummary() {
        Long spaceId = currentUserService.getCurrentSpaceId();
        Integer role = currentUserService.getCurrentRole();
        Long currentUserId = currentUserService.getCurrentUserId();

        Map<String, Object> result = new HashMap<>();
        if (spaceId == null) {
            result.put("modules", new ArrayList<>());
            result.put("todos", new ArrayList<>());
            result.put("expiring", new ArrayList<>());
            result.put("overdue", new ArrayList<>());
            result.put("recent", new ArrayList<>());
            return result;
        }

        // 模块计数
        List<Map<String, Object>> moduleStats = new ArrayList<>();
        for (ModuleServiceView view : moduleRegistry.all()) {
            Map<String, Object> stat = new HashMap<>();
            stat.put("moduleKey", view.moduleKey());
            stat.put("name", view.moduleName());
            stat.put("count", view.countVisible(spaceId, role, currentUserId));
            moduleStats.add(stat);
        }
        result.put("modules", moduleStats);

        // 今日待办（未勾选，创建时间倒序前 5）
        List<TodoVO> todos = todoService.visibleEntities(spaceId, role, currentUserId).stream()
                .filter(r -> r instanceof Todo)
                .map(r -> (Todo) r)
                .filter(t -> t.getChecked() == null || t.getChecked() != 1)
                .sorted(Comparator.comparing(BaseRecord::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .map(t -> (TodoVO) todoService.toPublicVO(t, role))
                .collect(Collectors.toList());
        result.put("todos", todos);

        // 全部可见记录（到期/最近共用）：保留"实体 → 所属模块视图"配对，避免按类型反查
        List<Map.Entry<ModuleServiceView, BaseRecord>> all = new ArrayList<>();
        for (ModuleServiceView view : moduleRegistry.all()) {
            for (BaseRecord record : view.visibleEntities(spaceId, role, currentUserId)) {
                all.add(new java.util.AbstractMap.SimpleEntry<>(view, record));
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate deadline = today.plusDays(30);

        List<BaseRecordVO> expiring = all.stream()
                .filter(e -> e.getValue().getRemindDate() != null
                        && !e.getValue().getRemindDate().isBefore(today)
                        && !e.getValue().getRemindDate().isAfter(deadline))
                .sorted(Comparator.comparing(e -> e.getValue().getRemindDate()))
                .limit(5)
                .map(e -> e.getKey().toPublicVO(e.getValue(), role))
                .collect(Collectors.toList());
        result.put("expiring", expiring);

        List<BaseRecordVO> overdue = all.stream()
                .filter(e -> e.getValue().getRemindDate() != null && e.getValue().getRemindDate().isBefore(today))
                .sorted(Comparator.comparing(e -> e.getValue().getRemindDate()))
                .limit(5)
                .map(e -> e.getKey().toPublicVO(e.getValue(), role))
                .collect(Collectors.toList());
        result.put("overdue", overdue);

        List<BaseRecordVO> recent = all.stream()
                .sorted(Comparator.comparing(e -> e.getValue().getCreatedAt(), Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8)
                .map(e -> e.getKey().toPublicVO(e.getValue(), role))
                .collect(Collectors.toList());
        result.put("recent", recent);

        return result;
    }
}

package com.homelog.service;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模块注册表：5 个内置模块的固定清单与按键查找。
 *
 * <p>去 EAV 化后模块不再是数据行，而是代码里的固定集合；顺序即菜单/看板顺序
 * （drug → todo → note → idoc → sidejob）。跨模块聚合场景
 * （搜索/首页/提醒/成员清理）统一通过本注册表遍历。
 */
@Component
public class ModuleRegistry {

    private final List<ModuleServiceView> views;
    private final Map<String, ModuleServiceView> byKey;

    public ModuleRegistry(DrugService drugService,
                          TodoService todoService,
                          NoteService noteService,
                          IdocService idocService,
                          SidejobService sidejobService) {
        this.views = Collections.unmodifiableList(Arrays.asList(
                drugService, todoService, noteService, idocService, sidejobService));
        Map<String, ModuleServiceView> map = new LinkedHashMap<>();
        for (ModuleServiceView view : views) {
            map.put(view.moduleKey(), view);
        }
        this.byKey = Collections.unmodifiableMap(map);
    }

    /** 全部模块视图（固定顺序） */
    public List<ModuleServiceView> all() {
        return views;
    }

    /** 按 key 查找；未知 key 返回 null */
    public ModuleServiceView byKey(String moduleKey) {
        return moduleKey != null ? byKey.get(moduleKey) : null;
    }
}
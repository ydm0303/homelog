package com.homelog.entity;

import java.util.Map;

/**
 * 家庭待办（module_key = todo）的完成态约定。
 *
 * <p>完成状态存放在 {@code jj_record.data_json} 的 {@code checked} 键里，
 * <b>不是一条 jj_field</b>：这样既有空间无需迁移就能看到勾选框，
 * 也不会混进表单渲染 —— 它由列表/详情的操作区直接切换，不属于用户填写的内容。
 *
 * <p>判定一律走 {@link #isDone(Map)}，不要在调用处写 {@code Boolean.TRUE.equals(...)}：
 * 同一个语义在历史数据里可能是 {@code true}、{@code 1} 或 {@code "true"}
 * （el-switch 写真布尔，导入与老表单写过数字），严格比较会把已完成的当成未完成。
 */
public final class TodoRecord {

    /** 模块标识 */
    public static final String MODULE_KEY = "todo";

    /** 完成态在 data_json 中的键 */
    public static final String CHECKED_KEY = "checked";

    private TodoRecord() {
    }

    public static boolean isTodo(String moduleKey) {
        return MODULE_KEY.equals(moduleKey);
    }

    /**
     * 该记录的字段值是否表示「已完成」。缺失、null 及任何假值都是未完成。
     */
    public static boolean isDone(Map<String, Object> dataJson) {
        if (dataJson == null) {
            return false;
        }
        Object value = dataJson.get(CHECKED_KEY);
        if (value == null) return false;
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        String s = value.toString().trim();
        return !s.isEmpty() && !"false".equalsIgnoreCase(s) && !"0".equals(s);
    }
}

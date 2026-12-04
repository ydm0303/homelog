/**
 * 家庭待办（module_key = todo）的完成态。
 *
 * 与后端 `com.homelog.entity.TodoRecord` 一一对应：完成状态存在
 * `data_json.checked`，不是一条 jj_field —— 所以它不出现在表单里，
 * 只由列表/详情的操作区切换。判定一律走 `isTodoDone`，不要写
 * `record.dataJson.checked === true`：历史数据里同一语义可能是
 * `true` / `1` / `'true'`（el-switch 写真布尔，导入和老表单写过数字）。
 */

export const TODO_MODULE_KEY = 'todo'

/** data_json 中承载完成态的键 */
export const TODO_CHECKED_KEY = 'checked'

export function isTodoDone(record: any): boolean {
  const value = record?.dataJson?.[TODO_CHECKED_KEY]
  if (value === null || value === undefined) return false
  if (typeof value === 'number') return value !== 0
  if (typeof value === 'string') {
    const s = value.trim()
    return s !== '' && s !== '0' && s.toLowerCase() !== 'false'
  }
  return Boolean(value)
}

/**
 * 待办的展示顺序：未完成在前、且各自保持「新建的在前」（后端已按 created_at DESC 返回）。
 * 用 Array.sort 的稳定性和「已完成沉底」这一个键达成，不改后端排序以免波及其他模块。
 */
export function sortByDone<T>(records: T[], doneOf: (item: T) => boolean): T[] {
  return [...records].sort((a, b) => Number(doneOf(a)) - Number(doneOf(b)))
}

/**
 * 切换完成态的更新载荷。
 *
 * 必须带上 remindDate：后端 RecordService.update 无条件用请求里的 remindDate
 * 重算并写回 remind_date 列，而该列只对药品模块能从 expire_date 自动派生。
 * 待办若不带这一字段，勾一下完成就会把提醒日期静默清成 NULL。
 */
export function buildToggleDonePayload(record: any, moduleId: number, done: boolean) {
  return {
    recordId: record.id,
    moduleId,
    dataJson: { ...record.dataJson, [TODO_CHECKED_KEY]: done },
    remindDate: record.remindDate ?? undefined
  }
}

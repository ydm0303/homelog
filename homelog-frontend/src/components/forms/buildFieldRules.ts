// 表单字段校验规则构建：按 MODULE_DEFS 的 formFields（required/number）生成
// el-form rules，保证前端必填校验与后端契约一致（PLAN-B-SPEC §2）。
import type { ModuleFieldDef } from '@/config/modules'

export interface FieldRule {
  required?: boolean
  message?: string
  trigger?: string | string[]
  validator?: (_rule: unknown, value: unknown, callback: (error?: Error) => void) => void
}

/** 由字段定义生成 rules 映射（key → rules） */
export function buildFieldRules(fields: ModuleFieldDef[]): Record<string, FieldRule[]> {
  const rules: Record<string, FieldRule[]> = {}

  for (const field of fields) {
    const list: FieldRule[] = []
    if (field.required) {
      const verb =
        field.type === 'select' || field.type === 'date' || field.type === 'member'
          ? '请选择'
          : '请输入'
      list.push({ required: true, message: `${verb}${field.label}`, trigger: ['blur', 'change'] })
    }
    if (field.type === 'number') {
      list.push({
        validator: (_rule, value, callback) => {
          if (value !== '' && value !== null && value !== undefined && isNaN(Number(value))) {
            callback(new Error('请输入有效数字'))
          } else {
            callback()
          }
        },
        trigger: 'blur'
      })
    }
    if (list.length > 0) rules[field.key] = list
  }

  return rules
}
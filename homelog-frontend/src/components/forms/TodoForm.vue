<template>
  <el-form
    ref="formRef"
    :model="form"
    :rules="rules"
    :disabled="disabled"
    label-width="100px"
    class="module-form"
    @submit.prevent="handleSubmit"
  >
    <el-form-item label="标题" prop="title">
      <el-input v-model="form.title" placeholder="请输入标题" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="截止日期" prop="dueDate">
      <el-date-picker
        v-model="form.dueDate"
        type="date"
        placeholder="选择截止日期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="分配给" prop="assigneeId">
      <el-select v-model="form.assigneeId" placeholder="请选择分配给" clearable filterable style="width: 100%">
        <el-option
          v-for="member in members"
          :key="member.userId"
          :label="member.nickName || member.username"
          :value="member.userId"
        />
      </el-select>
    </el-form-item>

    <el-form-item label="优先级" prop="priority">
      <el-radio-group v-model="form.priority">
        <el-radio v-for="option in PRIORITY_OPTIONS" :key="option.value" :label="option.value">
          {{ option.label }}
        </el-radio>
      </el-radio-group>
    </el-form-item>

    <el-form-item label="循环规则" prop="repeatRule">
      <el-input v-model="form.repeatRule" placeholder="如：每天 / 每周一 / 每月1号" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="备注" prop="remark">
      <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="请输入备注" />
    </el-form-item>

    <!-- checked 由列表复选框 / 详情页按钮控制，不在编辑表单展示 -->
    <el-form-item label="提醒日期" prop="remindDate">
      <el-date-picker
        v-model="form.remindDate"
        type="date"
        placeholder="选择提醒日期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="标签" prop="tags">
      <el-input
        v-model="form.tags"
        placeholder="多个标签用逗号分隔，如：家务,重要"
        clearable
      />
    </el-form-item>

    <el-form-item v-if="isAdmin" label="私密记录">
      <el-switch
        v-model="form.isPrivate"
        :active-value="1"
        :inactive-value="0"
        inline-prompt
        active-text="仅管理员可见"
        inactive-text="正常可见"
      />
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
// 家庭待办表单（硬编码字段，与 @/config/modules 的 todo.formFields 一致）
import { ref, reactive, watch, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { spaceApi } from '@/api'
import { MODULE_DEFS } from '@/config/modules'
import { buildFieldRules } from './buildFieldRules'
import { ElMessage } from 'element-plus'
import type { TodoVO, TodoPayload, SpaceMember } from '@/types'

const props = defineProps<{
  /** 编辑态的初始记录（VO）；新增态为草稿或 undefined */
  initial?: TodoVO | null
  /** 只读用户禁用全部控件 */
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'submit', payload: TodoPayload): void
  (e: 'cancel'): void
  (e: 'change', payload: TodoPayload): void
}>()

const authStore = useAuthStore()
const isAdmin = authStore.isAdmin

const formRef = ref<InstanceType<typeof import('element-plus').ElForm> | null>(null)
const rules = buildFieldRules(MODULE_DEFS.todo.formFields)

const PRIORITY_OPTIONS = MODULE_DEFS.todo.formFields.find(f => f.key === 'priority')?.options || []

/** 表单态：priority 有默认值 '' 且为单选，非空 */
type TodoFormState = TodoPayload & { priority: string }

const form = reactive<TodoFormState>({
  title: '',
  dueDate: '',
  assigneeId: null,
  priority: '',
  repeatRule: '',
  remark: '',
  tags: '',
  isPrivate: 0,
  remindDate: ''
})

// 编辑态/草稿回填
if (props.initial) {
  form.title = props.initial.title ?? ''
  form.dueDate = props.initial.dueDate ?? ''
  form.assigneeId = props.initial.assigneeId ?? null
  form.priority = props.initial.priority ?? ''
  form.repeatRule = props.initial.repeatRule ?? ''
  form.remark = props.initial.remark ?? ''
  form.tags = props.initial.tags ?? ''
  form.isPrivate = props.initial.isPrivate ?? 0
  form.remindDate = props.initial.remindDate ?? ''
}

// 空间成员（member 字段下拉；值=用户ID，与后端 ImportService 的成员映射一致）
const members = ref<SpaceMember[]>([])
async function fetchMembers() {
  try {
    const response = await spaceApi.getMembers()
    members.value = response.data || []
  } catch (e) {
    console.error('Failed to fetch space members:', e)
  }
}
onMounted(fetchMembers)

// 草稿自动保存依赖变更通知
watch(form, () => emit('change', getPayload()), { deep: true })

function getPayload(): TodoPayload {
  return {
    title: form.title,
    dueDate: form.dueDate || null,
    assigneeId: form.assigneeId ?? null,
    priority: form.priority || null,
    repeatRule: form.repeatRule || null,
    remark: form.remark || null,
    tags: form.tags,
    isPrivate: form.isPrivate,
    remindDate: form.remindDate || null
  }
}

function handleSubmit() {
  formRef.value?.validate((valid: boolean) => {
    if (!valid) {
      ElMessage.warning('请检查表单填写是否完整')
      return
    }
    emit('submit', getPayload())
  })
}

defineExpose({ submit: handleSubmit, getPayload })
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.module-form {
  :deep(.el-form-item) {
    margin-bottom: $spacing-lg-soft;
  }

  :deep(.el-form-item__label) {
    font-weight: $font-weight-medium;
    color: $text-primary;
  }

  :deep(.el-form-item__error) {
    font-size: $text-caption;
    margin-top: $spacing-xs;
  }
}
</style>

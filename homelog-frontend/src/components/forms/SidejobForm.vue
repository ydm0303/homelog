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
    <el-form-item label="副业名称" prop="title">
      <el-input v-model="form.title" placeholder="请输入副业名称" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="副业类型" prop="category">
      <el-radio-group v-model="form.category">
        <el-radio v-for="option in CATEGORY_OPTIONS" :key="option.value" :label="option.value">
          {{ option.label }}
        </el-radio>
      </el-radio-group>
    </el-form-item>

    <el-form-item label="状态" prop="status">
      <el-radio-group v-model="form.status">
        <el-radio v-for="option in STATUS_OPTIONS" :key="option.value" :label="option.value">
          {{ option.label }}
        </el-radio>
      </el-radio-group>
    </el-form-item>

    <el-form-item label="开始日期" prop="startDate">
      <el-date-picker
        v-model="form.startDate"
        type="date"
        placeholder="选择开始日期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="收入(元)" prop="income">
      <el-input-number v-model="form.income" :controls="true" :precision="2" placeholder="请输入收入" />
    </el-form-item>

    <el-form-item label="支出(元)" prop="cost">
      <el-input-number v-model="form.cost" :controls="true" :precision="2" placeholder="请输入支出" />
    </el-form-item>

    <el-form-item label="结算周期" prop="settleCycle">
      <el-radio-group v-model="form.settleCycle">
        <el-radio v-for="option in SETTLE_CYCLE_OPTIONS" :key="option.value" :label="option.value">
          {{ option.label }}
        </el-radio>
      </el-radio-group>
    </el-form-item>

    <el-form-item label="客户/平台" prop="client">
      <el-input v-model="form.client" placeholder="请输入客户/平台" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="负责人" prop="ownerId">
      <el-select v-model="form.ownerId" placeholder="请选择负责人" clearable filterable style="width: 100%">
        <el-option
          v-for="member in members"
          :key="member.userId"
          :label="member.nickName || member.username"
          :value="member.userId"
        />
      </el-select>
    </el-form-item>

    <el-form-item label="备注" prop="remark">
      <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="请输入备注" />
    </el-form-item>

    <el-form-item label="凭证截图" prop="images">
      <ImageUploader v-model="form.images" module-key="sidejob" :disabled="disabled" />
    </el-form-item>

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
        placeholder="多个标签用逗号分隔，如：副业,长期"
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
// 副业表单（硬编码字段，与 @/config/modules 的 sidejob.formFields 一致）
import { ref, reactive, watch, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { spaceApi } from '@/api'
import { MODULE_DEFS } from '@/config/modules'
import { buildFieldRules } from './buildFieldRules'
import ImageUploader from '@/components/ui/ImageUploader.vue'
import { ElMessage } from 'element-plus'
import type { SidejobVO, SidejobPayload, SpaceMember } from '@/types'

const props = defineProps<{
  /** 编辑态的初始记录（VO）；新增态为草稿或 undefined */
  initial?: SidejobVO | null
  /** 只读用户禁用全部控件 */
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'submit', payload: SidejobPayload): void
  (e: 'cancel'): void
  (e: 'change', payload: SidejobPayload): void
}>()

const authStore = useAuthStore()
const isAdmin = authStore.isAdmin

const formRef = ref<InstanceType<typeof import('element-plus').ElForm> | null>(null)
const rules = buildFieldRules(MODULE_DEFS.sidejob.formFields)

const CATEGORY_OPTIONS = MODULE_DEFS.sidejob.formFields.find(f => f.key === 'category')?.options || []
const STATUS_OPTIONS = MODULE_DEFS.sidejob.formFields.find(f => f.key === 'status')?.options || []
const SETTLE_CYCLE_OPTIONS = MODULE_DEFS.sidejob.formFields.find(f => f.key === 'settleCycle')?.options || []

/** 表单态：三个单选字段有默认值 ''，非空 */
type SidejobFormState = SidejobPayload & { category: string; status: string; settleCycle: string }

const form = reactive<SidejobFormState>({
  title: '',
  category: '',
  status: '',
  startDate: '',
  income: null,
  cost: null,
  settleCycle: '',
  client: '',
  ownerId: null,
  remark: '',
  images: [],
  tags: '',
  isPrivate: 0,
  remindDate: ''
})

// 编辑态/草稿回填
if (props.initial) {
  form.title = props.initial.title ?? ''
  form.category = props.initial.category ?? ''
  form.status = props.initial.status ?? ''
  form.startDate = props.initial.startDate ?? ''
  form.income = props.initial.income ?? null
  form.cost = props.initial.cost ?? null
  form.settleCycle = props.initial.settleCycle ?? ''
  form.client = props.initial.client ?? ''
  form.ownerId = props.initial.ownerId ?? null
  form.remark = props.initial.remark ?? ''
  form.images = Array.isArray(props.initial.images) ? props.initial.images : []
  form.tags = props.initial.tags ?? ''
  form.isPrivate = props.initial.isPrivate ?? 0
  form.remindDate = props.initial.remindDate ?? ''
}

// 空间成员（member 字段下拉；值=用户ID）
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

function getPayload(): SidejobPayload {
  return {
    title: form.title,
    category: form.category || null,
    status: form.status || null,
    startDate: form.startDate || null,
    income: form.income ?? null,
    cost: form.cost ?? null,
    settleCycle: form.settleCycle || null,
    client: form.client || null,
    ownerId: form.ownerId ?? null,
    remark: form.remark || null,
    images: form.images || [],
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

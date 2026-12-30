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
      <el-input v-model="form.title" placeholder="选填，一般留空由后端处理" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="证件类型" prop="docType">
      <el-radio-group v-model="form.docType">
        <el-radio v-for="option in DOC_TYPE_OPTIONS" :key="option.value" :label="option.value">
          {{ option.label }}
        </el-radio>
      </el-radio-group>
    </el-form-item>

    <el-form-item label="证件号" prop="docNumber">
      <el-input v-model="form.docNumber" placeholder="请输入证件号（仅管理员可见）" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="持有人" prop="holderId">
      <el-select v-model="form.holderId" placeholder="请选择持有人" clearable filterable style="width: 100%">
        <el-option
          v-for="member in members"
          :key="member.userId"
          :label="member.nickName || member.username"
          :value="member.userId"
        />
      </el-select>
    </el-form-item>

    <el-form-item label="签发日期" prop="issueDate">
      <el-date-picker
        v-model="form.issueDate"
        type="date"
        placeholder="选择签发日期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="有效期" prop="expireDate">
      <el-date-picker
        v-model="form.expireDate"
        type="date"
        placeholder="选择有效期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="发证机关" prop="issueAuthority">
      <el-input v-model="form.issueAuthority" placeholder="请输入发证机关" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="备注" prop="remark">
      <el-input v-model="form.remark" type="textarea" :rows="4" placeholder="请输入备注" />
    </el-form-item>

    <el-form-item label="扫描件" prop="images">
      <ImageUploader v-model="form.images" module-key="idoc" :disabled="disabled" />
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
        placeholder="多个标签用逗号分隔，如：重要,保险"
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
// 证件档案表单（硬编码字段，与 @/config/modules 的 idoc.formFields 一致）
// docNumber 为字段级私密：非管理员的 VO 中后端置 null，编辑时不回显。
import { ref, reactive, watch, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { spaceApi } from '@/api'
import { MODULE_DEFS } from '@/config/modules'
import { buildFieldRules } from './buildFieldRules'
import ImageUploader from '@/components/ui/ImageUploader.vue'
import { ElMessage } from 'element-plus'
import type { IdocVO, IdocPayload, SpaceMember } from '@/types'

const props = defineProps<{
  /** 编辑态的初始记录（VO）；新增态为草稿或 undefined */
  initial?: IdocVO | null
  /** 只读用户禁用全部控件 */
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'submit', payload: IdocPayload): void
  (e: 'cancel'): void
  (e: 'change', payload: IdocPayload): void
}>()

const authStore = useAuthStore()
const isAdmin = authStore.isAdmin

const formRef = ref<InstanceType<typeof import('element-plus').ElForm> | null>(null)
const rules = buildFieldRules(MODULE_DEFS.idoc.formFields)

const DOC_TYPE_OPTIONS = MODULE_DEFS.idoc.formFields.find(f => f.key === 'docType')?.options || []

/** 表单态：holderId 契约上必填（number），但未选择时为 null，提交前由必填校验兜底 */
type IdocFormState = Omit<IdocPayload, 'holderId'> & { holderId: number | null }

const form = reactive<IdocFormState>({
  title: '',
  docType: '',
  docNumber: '',
  holderId: null,
  issueDate: '',
  expireDate: '',
  issueAuthority: '',
  remark: '',
  images: [],
  tags: '',
  isPrivate: 0,
  remindDate: ''
})

// 编辑态/草稿回填
if (props.initial) {
  form.title = props.initial.title ?? ''
  form.docType = props.initial.docType ?? ''
  // 非管理员的 docNumber 后端已置 null，保持为空即可（提交时由必填校验兜底）
  form.docNumber = props.initial.docNumber ?? ''
  form.holderId = props.initial.holderId ?? null
  form.issueDate = props.initial.issueDate ?? ''
  form.expireDate = props.initial.expireDate ?? ''
  form.issueAuthority = props.initial.issueAuthority ?? ''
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

function getPayload(): IdocPayload {
  return {
    title: form.title || null,
    docType: form.docType,
    docNumber: form.docNumber,
    // 必填校验通过后 holderId 必为非空；提交前由 validate 兜底
    holderId: form.holderId as number,
    issueDate: form.issueDate || null,
    expireDate: form.expireDate || null,
    issueAuthority: form.issueAuthority || null,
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

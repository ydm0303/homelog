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
    <el-form-item label="药品名" prop="drugName">
      <el-input v-model="form.drugName" placeholder="请输入药品名" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="有效期" prop="expireDate">
      <el-date-picker
        v-model="form.expireDate"
        type="date"
        placeholder="选择有效期"
        value-format="YYYY-MM-DD"
        :clearable="false"
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="存放位置" prop="location">
      <el-input v-model="form.location" placeholder="请输入存放位置" clearable :maxlength="128" />
    </el-form-item>

    <el-form-item label="用法用量" prop="usageDosage">
      <el-input v-model="form.usageDosage" placeholder="请输入用法用量" clearable :maxlength="255" />
    </el-form-item>

    <el-form-item label="适用症状" prop="indications">
      <el-input v-model="form.indications" placeholder="请输入适用症状" clearable :maxlength="255" />
    </el-form-item>

    <el-form-item label="禁忌" prop="contraindication">
      <el-input v-model="form.contraindication" type="textarea" :rows="4" placeholder="请输入禁忌" />
    </el-form-item>

    <el-form-item label="购买日期" prop="purchaseDate">
      <el-date-picker
        v-model="form.purchaseDate"
        type="date"
        placeholder="选择购买日期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="剩余数量" prop="quantity">
      <el-input-number v-model="form.quantity" :controls="true" :precision="0" placeholder="请输入剩余数量" />
    </el-form-item>

    <el-form-item label="单位" prop="unit">
      <el-radio-group v-model="form.unit">
        <el-radio v-for="option in UNIT_OPTIONS" :key="option.value" :label="option.value">
          {{ option.label }}
        </el-radio>
      </el-radio-group>
    </el-form-item>

    <el-form-item label="最低库存" prop="minStock">
      <el-input-number v-model="form.minStock" :controls="true" :precision="0" placeholder="请输入最低库存" />
    </el-form-item>

    <el-form-item label="绑定成员" prop="memberId">
      <el-select v-model="form.memberId" placeholder="请选择绑定成员" clearable filterable style="width: 100%">
        <el-option
          v-for="member in members"
          :key="member.userId"
          :label="member.nickName || member.username"
          :value="member.userId"
        />
      </el-select>
    </el-form-item>

    <!-- 提醒日期：药品模块由后端按有效期派生，不单独展示 -->
    <el-form-item label="标签" prop="tags">
      <el-input
        v-model="form.tags"
        placeholder="多个标签用逗号分隔，如：家务,重要,药品"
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
// 药品档案表单（硬编码字段，与 @/config/modules 的 drug.formFields 一致）
// title 由后端自动取 drugName；remindDate 未显式传时取 expireDate，均不在表单展示。
import { ref, reactive, watch, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { spaceApi } from '@/api'
import { MODULE_DEFS } from '@/config/modules'
import { buildFieldRules } from './buildFieldRules'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import type { DrugVO, DrugPayload } from '@/types'
import type { SpaceMember } from '@/types'

const props = defineProps<{
  /** 编辑态的初始记录（VO）；新增态为草稿或 undefined */
  initial?: DrugVO | null
  /** 只读用户禁用全部控件 */
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'submit', payload: DrugPayload): void
  (e: 'cancel'): void
  (e: 'change', payload: DrugPayload): void
}>()

const authStore = useAuthStore()
const isAdmin = authStore.isAdmin

const formRef = ref<InstanceType<typeof import('element-plus').ElForm> | null>(null)
const rules = buildFieldRules(MODULE_DEFS.drug.formFields)

const UNIT_OPTIONS = MODULE_DEFS.drug.formFields.find(f => f.key === 'unit')?.options || []

/** 表单态：unit 有默认值 '盒' 且为单选，非空 */
type DrugFormState = DrugPayload & { unit: string }

const form = reactive<DrugFormState>({
  drugName: '',
  // 旧 UI 默认值：有效期=今天+2年、购买日期=今天、单位=盒、最低库存=2、数量=0
  expireDate: dayjs().add(2, 'year').format('YYYY-MM-DD'),
  location: '',
  usageDosage: '',
  indications: '',
  contraindication: '',
  purchaseDate: dayjs().format('YYYY-MM-DD'),
  quantity: 0,
  unit: '盒',
  minStock: 2,
  memberId: null,
  tags: '',
  isPrivate: 0
})

// 编辑态/草稿回填
if (props.initial) {
  const init = props.initial as Partial<DrugPayload>
  form.drugName = init.drugName ?? ''
  form.expireDate = init.expireDate ?? form.expireDate
  form.location = init.location ?? ''
  form.usageDosage = init.usageDosage ?? ''
  form.indications = init.indications ?? ''
  form.contraindication = init.contraindication ?? ''
  form.purchaseDate = init.purchaseDate ?? ''
  form.quantity = init.quantity ?? 0
  form.unit = init.unit ?? '盒'
  form.minStock = init.minStock ?? 2
  form.memberId = init.memberId ?? null
  form.tags = (props.initial.tags as string) ?? ''
  form.isPrivate = props.initial.isPrivate ?? 0
}

// 空间成员（member 字段下拉，沿用 DynamicFieldRenderer 的取数方式；值=用户ID）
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

function getPayload(): DrugPayload {
  return {
    drugName: form.drugName,
    expireDate: form.expireDate,
    location: form.location || null,
    usageDosage: form.usageDosage || null,
    indications: form.indications || null,
    contraindication: form.contraindication || null,
    purchaseDate: form.purchaseDate || null,
    quantity: form.quantity ?? null,
    unit: form.unit || null,
    minStock: form.minStock ?? null,
    memberId: form.memberId ?? null,
    tags: form.tags,
    isPrivate: form.isPrivate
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
    font-weight: 500;
    color: $text-primary;
  }

  :deep(.el-form-item__error) {
    font-size: $text-caption;
    margin-top: $spacing-xs;
  }
}
</style>

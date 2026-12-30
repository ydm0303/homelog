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

    <el-form-item label="内容" prop="content">
      <el-input v-model="form.content" type="textarea" :rows="4" placeholder="记点什么..." />
    </el-form-item>

    <el-form-item label="图片" prop="images">
      <ImageUploader v-model="form.images" module-key="note" :disabled="disabled" />
    </el-form-item>

    <el-form-item label="拍摄日期" prop="shootDate">
      <el-date-picker
        v-model="form.shootDate"
        type="date"
        placeholder="选择拍摄日期"
        value-format="YYYY-MM-DD"
        clearable
        style="width: 100%"
      />
    </el-form-item>

    <el-form-item label="地点" prop="location">
      <el-input v-model="form.location" placeholder="请输入地点" clearable :maxlength="128" />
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
        placeholder="多个标签用逗号分隔，如：旅行,孩子"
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
// 生活记事相册表单（硬编码字段，与 @/config/modules 的 note.formFields 一致）
import { ref, reactive, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { MODULE_DEFS } from '@/config/modules'
import { buildFieldRules } from './buildFieldRules'
import ImageUploader from '@/components/ui/ImageUploader.vue'
import { ElMessage } from 'element-plus'
import type { NoteVO, NotePayload } from '@/types'

const props = defineProps<{
  /** 编辑态的初始记录（VO）；新增态为草稿或 undefined */
  initial?: NoteVO | null
  /** 只读用户禁用全部控件 */
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'submit', payload: NotePayload): void
  (e: 'cancel'): void
  (e: 'change', payload: NotePayload): void
}>()

const authStore = useAuthStore()
const isAdmin = authStore.isAdmin

const formRef = ref<InstanceType<typeof import('element-plus').ElForm> | null>(null)
const rules = buildFieldRules(MODULE_DEFS.note.formFields)

const form = reactive<NotePayload>({
  title: '',
  content: '',
  images: [],
  shootDate: '',
  location: '',
  tags: '',
  isPrivate: 0,
  remindDate: ''
})

// 编辑态/草稿回填
if (props.initial) {
  form.title = props.initial.title ?? ''
  form.content = props.initial.content ?? ''
  form.images = Array.isArray(props.initial.images) ? props.initial.images : []
  form.shootDate = props.initial.shootDate ?? ''
  form.location = props.initial.location ?? ''
  form.tags = props.initial.tags ?? ''
  form.isPrivate = props.initial.isPrivate ?? 0
  form.remindDate = props.initial.remindDate ?? ''
}

// 草稿自动保存依赖变更通知
watch(form, () => emit('change', getPayload()), { deep: true })

function getPayload(): NotePayload {
  return {
    title: form.title,
    content: form.content || null,
    // 图片仅当显式携带时更新（旧 update 语义），这里始终携带数组
    images: form.images || [],
    shootDate: form.shootDate || null,
    location: form.location || null,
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
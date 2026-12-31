<template>
  <div class="record-edit-page" v-if="moduleDef">
    <!-- 页面头部 -->
    <PageHeader :title="isEdit ? '编辑记录' : '新增记录'" back @back="goBack">
      <template #tag>
        <el-tag :type="getModuleTagType(moduleKey)" size="default">
          {{ moduleDef.name }}
        </el-tag>
      </template>
    </PageHeader>

    <!-- 表单壳：按 moduleKey 渲染对应模块的固定表单 -->
    <AppCard class="edit-card">
      <component
        :is="formComponent"
        v-if="formReady"
        ref="moduleFormRef"
        :initial="initialRecord"
        :disabled="isReadonly"
        @submit="handleSave"
        @cancel="goBack"
        @change="handleFormChange"
      />
      <el-skeleton v-else :rows="8" animated />

      <template #footer v-if="canSave && formReady">
        <div class="edit-action-bar">
          <el-button
            v-if="isEdit"
            @click="handleDelete"
            type="danger"
            :disabled="saving"
          >
            <el-icon><Delete /></el-icon>
            删除
          </el-button>
          <el-button @click="triggerSubmit" type="primary" :loading="saving">
            <el-icon><Check /></el-icon>
            {{ isEdit ? '保存' : '创建' }}
          </el-button>
        </div>
      </template>
    </AppCard>

    <!-- 草稿保存提示 -->
    <el-tooltip
      v-if="showDraftSaved"
      content="草稿已自动保存"
      placement="top"
      class="draft-tooltip"
    >
      <el-icon class="draft-saved-icon"><Check /></el-icon>
    </el-tooltip>
  </div>

  <!-- 模块不存在 / 表单加载中 -->
  <div v-else class="loading-state">
    <el-skeleton :rows="8" animated />
  </div>
</template>

<script setup lang="ts">
// 记录编辑壳：模块定义静态来自 @/config/modules，编辑态先拉详情再按 moduleKey
// 渲染对应 Form 组件；Form 校验通过后 emit submit(payload)，由本壳负责落库。
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { getModuleApi } from '@/api'
import { getModuleDef } from '@/config/modules'
import PageHeader from '@/components/ui/PageHeader.vue'
import AppCard from '@/components/ui/AppCard.vue'
import DrugForm from '@/components/forms/DrugForm.vue'
import TodoForm from '@/components/forms/TodoForm.vue'
import NoteForm from '@/components/forms/NoteForm.vue'
import IdocForm from '@/components/forms/IdocForm.vue'
import SidejobForm from '@/components/forms/SidejobForm.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Check } from '@element-plus/icons-vue'
import { getModuleTagType } from '@/utils/module'
import type { Component } from 'vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const recordId = route.params.recordId as string
const moduleKey = route.params.moduleKey as string
const isEdit = computed(() => !!recordId)

// 静态模块定义（无请求）；未知 moduleKey 直接回首页
const moduleDef = computed(() => getModuleDef(moduleKey))

const FORM_COMPONENTS: Record<string, Component> = {
  drug: DrugForm,
  todo: TodoForm,
  note: NoteForm,
  idoc: IdocForm,
  sidejob: SidejobForm
}
const formComponent = computed(() => FORM_COMPONENTS[moduleKey])

const isReadonly = computed(() => authStore.isReadonly)
const canSave = computed(() => !isReadonly.value)

const initialRecord = ref<Record<string, any> | null>(null)
const formReady = ref(!isEdit.value)
const saving = ref(false)
const showDraftSaved = ref(false)
const moduleFormRef = ref<any>(null)

// 最近一次表单 payload（草稿自动保存用）
let latestPayload: Record<string, any> | null = null

onMounted(async () => {
  if (!moduleDef.value) {
    ElMessage.error('模块不存在')
    router.push('/')
    return
  }

  if (isEdit.value) {
    await fetchRecord()
  } else {
    // 新增：恢复 1 小时内的草稿作为初始值
    restoreDraft()
  }

  formReady.value = true
  startAutoSave()
})

async function fetchRecord() {
  try {
    const response = await getModuleApi(moduleKey).detail(Number(recordId))
    initialRecord.value = response.data || null
  } catch (error) {
    console.error('Failed to fetch record:', error)
    ElMessage.error('获取记录详情失败')
    router.push(`/module/${moduleKey}`)
  }
}

function handleFormChange(payload: Record<string, any>) {
  latestPayload = payload
}

/** 底部「保存/创建」按钮：触发 Form 内部校验后走 submit 事件 */
function triggerSubmit() {
  moduleFormRef.value?.submit()
}

async function handleSave(payload: Record<string, any>) {
  saving.value = true
  try {
    const api = getModuleApi(moduleKey)
    if (isEdit.value) {
      await api.update({ id: Number(recordId), ...payload })
      ElMessage.success('保存成功')
      clearDraft()
      // 保存后回退到来源页（从详情进来即回详情，详情页会重新拉取最新数据）；
      // 无历史记录可退（如直接打开编辑链接）时兜底跳详情
      if (window.history.state?.back) {
        router.back()
      } else {
        router.replace(`/module/${moduleKey}/${recordId}`)
      }
    } else {
      const response = await api.create(payload)
      ElMessage.success('创建成功')
      clearDraft()
      // 用 replace 而非 push：把历史栈里的"创建页"原位替换成详情页，
      // 这样详情页点返回会回到列表页，而不是已提交过的创建表单
      router.replace(`/module/${moduleKey}/${response.data.id}`)
    }
  } catch (error) {
    console.error('Save failed:', error)
    ElMessage.error(isEdit.value ? '保存失败' : '创建失败')
  } finally {
    saving.value = false
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定要删除这条记录吗？删除后不可恢复', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    })
    await getModuleApi(moduleKey).remove(Number(recordId))
    ElMessage.success('删除成功')
    router.push(`/module/${moduleKey}`)
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

function goBack() {
  // 优先回退到来源页（列表/详情），避免 push 追加历史后
  // "返回"又落回编辑页或已提交的创建表单；无历史记录时兜底跳转
  if (window.history.state?.back) {
    router.back()
  } else {
    router.replace(isEdit.value ? `/module/${moduleKey}/${recordId}` : `/module/${moduleKey}`)
  }
}

// ============ 草稿（仅新增流程） ============
let autoSaveTimer: number
function startAutoSave() {
  autoSaveTimer = window.setInterval(() => {
    if (!saving.value && !isEdit.value && hasDraftContent(latestPayload)) {
      saveDraft()
    }
  }, 30000) // 30秒

  // 页面卸载前保存
  window.addEventListener('beforeunload', saveDraft)
}

function draftKey() {
  return `draft_${moduleKey}_${recordId || 'new'}`
}

/** payload 是否有实质内容（排除私密开关等元信息） */
function hasDraftContent(payload: Record<string, any> | null): boolean {
  if (!payload) return false
  return Object.entries(payload).some(([key, value]) => {
    if (key === 'isPrivate') return false
    if (Array.isArray(value)) return value.length > 0
    return value !== '' && value !== null && value !== undefined
  })
}

function saveDraft() {
  // 草稿只服务新增流程，编辑态直接保存即可
  if (isEdit.value) return
  if (!hasDraftContent(latestPayload)) return

  const draft = {
    ...(latestPayload || {}),
    updatedAt: Date.now()
  }
  localStorage.setItem(draftKey(), JSON.stringify(draft))
  showDraftSaved.value = true
  // 2秒后自动隐藏
  setTimeout(() => {
    showDraftSaved.value = false
  }, 2000)
}

function clearDraft() {
  localStorage.removeItem(draftKey())
}

// 恢复草稿
function restoreDraft() {
  const saved = localStorage.getItem(draftKey())
  if (saved) {
    try {
      const draft = JSON.parse(saved)
      // 只恢复 1 小时内的草稿
      if (Date.now() - draft.updatedAt < 3600000) {
        delete draft.updatedAt
        initialRecord.value = draft
        ElMessage.info('已恢复草稿')
      }
    } catch (e) {
      console.error('Failed to restore draft:', e)
    }
  }
}

// 组件卸载清理
onUnmounted(() => {
  clearInterval(autoSaveTimer)
  window.removeEventListener('beforeunload', saveDraft)
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.record-edit-page {
  :deep(el-switch) {
    margin-top: $spacing-xs;
  }
}

// 底部操作栏：位于卡片 footer 内的普通行，不做悬浮/吸底
.edit-action-bar {
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}

.loading-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
}

.edit-card {
  max-width: 960px;
}
</style>

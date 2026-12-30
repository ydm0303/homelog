<template>
  <div class="record-detail-page" v-if="record">
    <!-- 返回按钮 + 操作栏 -->
    <PageHeader :title="record.title || '无标题记录'" back @back="goBack">
      <template #tag>
        <el-tag :type="getModuleTagType(record.moduleKey)" size="default">
          {{ record.moduleName }}
        </el-tag>
      </template>

      <template #actions>
        <el-dropdown size="default">
          <el-button>
            操作 <el-icon><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="canEdit" @click="goToEdit">
                <el-icon><Edit /></el-icon>
                编辑
              </el-dropdown-item>
              <el-dropdown-item v-if="canDelete" @click="handleDelete" class="danger-item">
                <el-icon><Delete /></el-icon>
                删除
              </el-dropdown-item>
              <el-dropdown-item v-if="record.isPrivate === 0" @click="togglePrivate(true)">
                <el-icon><Lock /></el-icon>
                设为私密
              </el-dropdown-item>
              <el-dropdown-item v-if="record.isPrivate === 1" @click="togglePrivate(false)">
                <el-icon><Unlock /></el-icon>
                取消私密
              </el-dropdown-item>
              <el-dropdown-item @click="exportRecord">
                <el-icon><Download /></el-icon>
                导出记录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </template>
    </PageHeader>

    <!-- 私密标记 -->
    <el-alert
      v-if="record.isPrivate === 1 && isAdmin"
      title="此记录为私密记录，仅管理员可见"
      type="warning"
      show-icon
      class="private-alert"
    />

    <!-- 详情内容 -->
    <el-card class="detail-card" shadow="never">
      <!-- 药品专属：有效期状态 + 库存 + 快捷操作 -->
      <div v-if="isDrugModule" class="drug-panel">
        <div class="drug-status" :class="expiryStatusClass">
          <span class="drug-status-label">有效期</span>
          <span class="drug-status-date">
            {{ (record as DrugVO).expireDate ? formatDate((record as DrugVO).expireDate) : '未设置' }}
          </span>
          <span v-if="expiryStatusText" class="drug-status-days">{{ expiryStatusText }}</span>
        </div>
        <div class="drug-stock" :class="{ 'stock-low': isLowStock }">
          <span class="drug-status-label">库存</span>
          <span class="drug-status-value">
            {{ (record as DrugVO).quantity ?? '—' }} {{ (record as DrugVO).unit || '' }}
          </span>
          <span v-if="isLowStock" class="drug-status-days">库存不足</span>
        </div>
        <div v-if="canEdit" class="drug-actions">
          <el-button size="small" :disabled="busy" @click="adjustQuantity(-1)">
            <el-icon><Minus /></el-icon>
            已服用
          </el-button>
          <el-button size="small" type="primary" plain :disabled="busy" @click="adjustQuantity(1)">
            <el-icon><Plus /></el-icon>
            补货
          </el-button>
        </div>
      </div>

      <!-- 待办专属：完成状态 + 快捷操作 -->
      <div v-if="isTodoModule" class="todo-panel">
        <div class="todo-status" :class="{ 'is-done': isDone }">
          <span class="todo-status-label">状态</span>
          <span class="todo-status-value">{{ isDone ? '已完成' : '未完成' }}</span>
          <span v-if="(record as TodoVO).dueDate" class="todo-status-due">截止 {{ formatDate((record as TodoVO).dueDate!) }}</span>
        </div>
        <div v-if="canEdit" class="todo-actions">
          <el-button v-if="!isDone" type="primary" plain :disabled="busy" @click="toggleChecked(true)">
            <el-icon><Check /></el-icon>
            标记完成
          </el-button>
          <el-button v-else :disabled="busy" @click="toggleChecked(false)">
            <el-icon><RefreshLeft /></el-icon>
            重新打开
          </el-button>
        </div>
      </div>

      <!-- 图片画廊（note/idoc/sidejob 的 images 字段） -->
      <div v-if="recordImages.length > 0" class="image-gallery">
        <h3 class="section-title">
          <el-icon><Picture /></el-icon>
          图片 ({{ recordImages.length }})
        </h3>
        <div class="gallery-grid">
          <div
            v-for="(img, index) in recordImages"
            :key="index"
            class="gallery-item"
            role="button"
            tabindex="0"
            :aria-label="`查看图片 ${Number(index) + 1}`"
            @click="openImagePreview(Number(index))"
            @keyup.enter="openImagePreview(Number(index))"
          >
            <img :src="getImageUrl(img)" :alt="`图片 ${Number(index) + 1}`" loading="lazy" />
            <div class="image-overlay">
              <el-icon><ZoomIn /></el-icon>
            </div>
          </div>
        </div>
      </div>

      <!-- 字段详情（由 MODULE_DEFS detailFields 驱动） -->
      <div class="fields-section">
        <h3 class="section-title">
          <el-icon><Document /></el-icon>
          详细信息
        </h3>

        <div class="fields-grid">
          <div
            v-for="field in detailFields"
            :key="field.key"
            class="field-item"
          >
            <label class="field-label">{{ field.label }}</label>
            <div class="field-value">
              <span
                v-if="isEmptyValue(getFieldValue(field.key))"
                class="empty-value"
              >—</span>

              <el-tag
                v-else-if="field.type === 'member'"
                effect="plain"
                size="small"
              >
                {{ getMemberName(getFieldValue(field.key)) }}
              </el-tag>

              <el-tag
                v-else-if="field.type === 'select'"
                effect="plain"
                size="small"
              >
                {{ getOptionLabel(field, getFieldValue(field.key)) }}
              </el-tag>

              <el-tag
                v-else-if="field.type === 'boolean'"
                :type="getFieldValue(field.key) ? 'success' : 'info'"
                size="small"
              >
                {{ getFieldValue(field.key) ? '是' : '否' }}
              </el-tag>

              <pre
                v-else-if="field.type === 'textarea'"
                class="textarea-value"
              >{{ getFieldValue(field.key) }}</pre>

              <template v-else-if="field.type === 'date'">
                {{ formatFieldDate(getFieldValue(field.key)) }}
              </template>

              <template v-else>
                {{ getFieldValue(field.key) }}
              </template>
            </div>
          </div>
        </div>

        <!-- 证件号字段级私密提示（非管理员：后端已剔除 docNumber） -->
        <div v-if="moduleKey === 'idoc' && !isAdmin" class="private-fields-notice">
          <el-icon><Lock /></el-icon>
          <span>证件号仅管理员可见</span>
        </div>
      </div>

      <!-- 标签 -->
      <div v-if="record.tags" class="tags-section">
        <h3 class="section-title">
          <el-icon><PriceTag /></el-icon>
          标签
        </h3>
        <div class="tags-list">
          <el-tag
            v-for="tag in record.tags.split(',')"
            :key="tag"
            size="default"
            effect="plain"
            class="tag-item"
          >
            {{ tag.trim() }}
          </el-tag>
        </div>
      </div>

      <!-- 元信息 -->
      <div class="meta-section">
        <h3 class="section-title">
          <el-icon><InfoFilled /></el-icon>
          记录信息
        </h3>
        <div class="meta-grid">
          <div class="meta-item">
            <span class="meta-label">创建人</span>
            <span class="meta-value">{{ record.creatorName }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">创建时间</span>
            <span class="meta-value">{{ formatDateTime(record.createdAt) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">更新时间</span>
            <span class="meta-value">{{ formatDateTime(record.updatedAt) }}</span>
          </div>
          <div v-if="record.remindDate" class="meta-item">
            <span class="meta-label">提醒日期</span>
            <span class="meta-value" :class="getRemindClass(record.remindDate)">
              {{ formatDate(record.remindDate) }}
            </span>
          </div>
          <div class="meta-item">
            <span class="meta-label">所属模块</span>
            <span class="meta-value">{{ record.moduleName }}</span>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 图片预览弹窗 -->
    <el-dialog
      v-model="imagePreviewVisible"
      :fullscreen="true"
      :close-on-click-modal="true"
      class="image-preview-dialog"
    >
      <img
        v-if="currentPreviewIndex >= 0"
        :src="getImageUrl(recordImages[currentPreviewIndex])"
        alt="预览图片"
        class="preview-image"
      />
      <template #footer>
        <div class="preview-nav">
          <el-button
            v-if="currentPreviewIndex > 0"
            @click="currentPreviewIndex--"
            circle
          >
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <span>{{ currentPreviewIndex + 1 }} / {{ recordImages.length }}</span>
          <el-button
            v-if="currentPreviewIndex < recordImages.length - 1"
            @click="currentPreviewIndex++"
            circle
          >
            <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>

  <!-- 加载中 -->
  <div v-else class="loading-state">
    <el-skeleton :rows="5" animated />
  </div>
</template>

<script setup lang="ts">
// 记录详情：按 moduleKey 静态取 detailFields 渲染字段网格 + images 图片画廊。
// 不再有 dataJson 分支；idoc 的 docNumber 由后端做私密剔除，前端直接渲染非空值。
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { getModuleApi, spaceApi } from '@/api'
import { getModuleDef } from '@/config/modules'
import {
  ArrowLeft, ArrowDown, Edit, Delete, Lock, Unlock, Download,
  Picture, Document, PriceTag, InfoFilled, ZoomIn, ArrowRight, Minus, Plus,
  Check, RefreshLeft
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/ui/PageHeader.vue'
import { formatDate as formatDateSafe, formatDateTime as formatDateTimeSafe, dayDiffFromToday } from '@/utils/date'
import { resolveFileUrl } from '@/utils/file'
import { getModuleTagType } from '@/utils/module'
import { getExpiryState } from '@/utils/drug'
import type { ModuleFieldDef } from '@/config/modules'
import type { ModuleVO, DrugVO, TodoVO, SpaceMember } from '@/types'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const recordId = route.params.recordId as string
const moduleKey = route.params.moduleKey as string

const record = ref<ModuleVO | null>(null)
const busy = ref(false)

const imagePreviewVisible = ref(false)
const currentPreviewIndex = ref(0)

// 空间成员（用于把 member 字段的 ID 映射成姓名；值=用户ID）
const members = ref<SpaceMember[]>([])

const isAdmin = computed(() => authStore.isAdmin)

const canEdit = computed(() => {
  if (!authStore.canWrite) return false
  if (isAdmin.value) return true
  return Number(record.value?.creatorId) === Number(authStore.user?.id)
})

const canDelete = computed(() => authStore.canDelete)

const moduleDef = computed(() => getModuleDef(moduleKey))
const detailFields = computed<ModuleFieldDef[]>(() => moduleDef.value?.detailFields || [])

const isDrugModule = computed(() => moduleKey === 'drug')
const isTodoModule = computed(() => moduleKey === 'todo')
const isDone = computed(() => (record.value as TodoVO | null)?.checked === true)

// images 字段（note/idoc/sidejob）；其余模块为空数组
const recordImages = computed<string[]>(() => {
  const images = (record.value as { images?: string[] | null } | null)?.images
  return Array.isArray(images) ? images : []
})

// 药品有效期状态（列表/详情共用 getExpiryState，避免各写各的过期逻辑）
const expiryState = computed(() =>
  isDrugModule.value ? getExpiryState((record.value as DrugVO | null)?.expireDate) : null
)
const expiryStatusClass = computed(() => {
  const s = expiryState.value
  if (!s) return ''
  return s.status === 'expired' ? 'expired' : s.status === 'soon' ? 'soon' : 'normal'
})
const expiryStatusText = computed(() => {
  const s = expiryState.value
  if (!s) return ''
  if (s.status === 'expired') return `已过期 ${Math.abs(s.days)} 天`
  if (s.days === 0) return '今天到期'
  return `剩余 ${s.days} 天`
})
const isLowStock = computed(() => {
  const drug = record.value as DrugVO | null
  const q = Number(drug?.quantity)
  const min = Number(drug?.minStock)
  if (Number.isNaN(q) || Number.isNaN(min)) return false
  return q < min
})

onMounted(async () => {
  await fetchRecord()
  await fetchMembers()
})

async function fetchMembers() {
  try {
    const response = await spaceApi.getMembers()
    members.value = response.data || []
  } catch (e) {
    console.error('Failed to fetch space members:', e)
  }
}

async function fetchRecord() {
  if (!moduleDef.value) {
    ElMessage.error('模块不存在')
    router.push('/')
    return
  }

  try {
    const response = await getModuleApi(moduleKey).detail(Number(recordId))
    record.value = (response.data || null) as ModuleVO | null
  } catch (error) {
    console.error('Failed to fetch record:', error)
    ElMessage.error('获取记录详情失败')
    router.push(`/module/${moduleKey}`)
  }
}

function goBack() {
  router.back()
}

function goToEdit() {
  router.push(`/module/${moduleKey}/${recordId}/edit`)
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

/** 后端 update 为整份字段覆盖：把当前 VO 展开为请求体，再叠加要改的字段 */
function toUpdatePayload(overrides: Record<string, any> = {}) {
  const payload: Record<string, any> = { ...((record.value as any) || {}), ...overrides }
  ;['spaceId', 'moduleKey', 'moduleName', 'creatorId', 'creatorName', 'createdAt', 'updatedAt'].forEach(
    key => delete payload[key]
  )
  return payload
}

async function togglePrivate(isPrivate: boolean) {
  try {
    await getModuleApi(moduleKey).update(toUpdatePayload({ isPrivate: isPrivate ? 1 : 0 }))
    ElMessage.success(isPrivate ? '已设为私密' : '已取消私密')
    if (record.value) record.value.isPrivate = isPrivate ? 1 : 0
  } catch {
    ElMessage.error('操作失败')
  }
}

function exportRecord() {
  // TODO: 实现单条记录导出
  ElMessage.info('单条记录导出功能开发中...')
}

async function adjustQuantity(delta: number) {
  const drug = record.value as DrugVO | null
  if (!drug) return

  const current = Number(drug.quantity ?? 0)
  const next = Math.max(0, current + delta)
  if (next === current) return

  busy.value = true
  try {
    await getModuleApi(moduleKey).update(toUpdatePayload({ quantity: next }))
    drug.quantity = next
    ElMessage.success(delta > 0 ? '已补货 +1' : '已服用 -1')
  } catch {
    ElMessage.error('操作失败')
  } finally {
    busy.value = false
  }
}

async function toggleChecked(checked: boolean) {
  busy.value = true
  try {
    await getModuleApi(moduleKey).update(toUpdatePayload({ checked }))
    const todo = record.value as TodoVO | null
    if (todo) todo.checked = checked
    ElMessage.success(checked ? '已标记完成' : '已重新打开')
  } catch {
    ElMessage.error('操作失败')
  } finally {
    busy.value = false
  }
}

function openImagePreview(index: number) {
  currentPreviewIndex.value = index
  imagePreviewVisible.value = true
}

function getImageUrl(path: string) {
  return resolveFileUrl(path)
}

/** 从当前记录取字段值（扁平 VO，无 dataJson） */
function getFieldValue(key: string): any {
  return (record.value as Record<string, any> | null)?.[key]
}

function isEmptyValue(value: any): boolean {
  return value === null || value === undefined || value === ''
}

function getOptionLabel(field: ModuleFieldDef, value: any): string {
  const opt = (field.options || []).find(o => String(o.value) === String(value))
  return opt?.label || String(value)
}

// 把 member 字段存的值（用户 ID）映射成昵称/用户名
function getMemberName(value: any): string {
  const member = members.value.find((m: SpaceMember) => String(m.userId) === String(value))
  return member?.nickName || member?.username || String(value)
}

function formatFieldDate(value: any): string {
  return formatDateSafe(value)
}

function getRemindClass(remindDate: string) {
  const diff = dayDiffFromToday(remindDate)
  if (diff === null) return ''
  if (diff < 0) return 'remind-overdue'
  if (diff <= 3) return 'remind-soon'
  return ''
}

function formatDate(dateStr: string) {
  return formatDateSafe(dateStr)
}

function formatDateTime(dateStr: string) {
  return formatDateTimeSafe(dateStr, 'YYYY-MM-DD HH:mm:ss')
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.record-detail-page {
  .detail-card {
    .section-title {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 16px;
      font-weight: 600;
      color: $text-primary;
      margin: 0 0 16px;
      padding-bottom: 12px;
      border-bottom: 1px solid $border-color-light;

      el-icon {
        font-size: 18px;
        color: $primary-text;
      }
    }

    .section-title:first-child {
      margin-top: 0;
    }
  }

  .image-gallery {
    margin-bottom: 24px;

    .gallery-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
      gap: 12px;
    }

    .gallery-item {
      position: relative;
      aspect-ratio: 4/3;
      border-radius: $border-radius-base;
      overflow: hidden;
      cursor: pointer;
      border: 1px solid $border-color;

      img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        transition: transform 0.3s ease;
      }

      &:hover img {
        transform: scale(1.05);
      }

      .image-overlay {
        position: absolute;
        inset: 0;
        background: rgba(0, 0, 0, 0.4);
        display: flex;
        align-items: center;
        justify-content: center;
        opacity: 0;
        transition: opacity 0.2s ease;
        color: $card-bg;
        font-size: 24px;
      }

      &:hover .image-overlay {
        opacity: 1;
      }
    }
  }

  .drug-panel {
    display: flex;
    align-items: stretch;
    gap: 12px;
    flex-wrap: wrap;
    padding: 16px;
    margin-bottom: 24px;
    background: $surface-warm;
    border: 1px solid $border-color-light;
    border-radius: $border-radius-base;

    .drug-status,
    .drug-stock {
      flex: 1;
      min-width: 160px;
      display: flex;
      flex-direction: column;
      gap: 6px;
      padding: 12px 16px;
      border-radius: $border-radius-base;
      background: $card-bg;

      .drug-status-label {
        font-size: $text-caption;
        color: $text-secondary;
      }

      .drug-status-date,
      .drug-status-value {
        font-size: 20px;
        font-weight: 600;
        color: $text-primary;
      }

      .drug-status-days {
        font-size: 13px;
        font-weight: 500;
      }

      &.expired {
        .drug-status-date,
        .drug-status-days {
          color: $danger-text;
        }
      }

      &.soon {
        .drug-status-date,
        .drug-status-days {
          color: $warning-text;
        }
      }

      &.normal {
        .drug-status-date,
        .drug-status-days {
          color: $success-text;
        }
      }

      &.stock-low {
        .drug-status-value,
        .drug-status-days {
          color: $danger-text;
        }
      }
    }

    .drug-actions {
      display: flex;
      align-items: center;
      gap: 8px;
    }
  }

  .todo-panel {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
    padding: 16px;
    margin-bottom: 24px;
    background: $surface-warm;
    border: 1px solid $border-color-light;
    border-radius: $border-radius-base;

    .todo-status {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px 16px;
      border-radius: $border-radius-base;
      background: $card-bg;

      .todo-status-label {
        font-size: $text-caption;
        color: $text-secondary;
      }

      .todo-status-value {
        font-size: 18px;
        font-weight: 600;
        color: $text-primary;
      }

      .todo-status-due {
        font-size: 13px;
        color: $text-secondary;
      }

      &.is-done {
        .todo-status-value {
          color: $success-text;
        }
      }
    }

    .todo-actions {
      display: flex;
      align-items: center;
      gap: 8px;
    }
  }

  .fields-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
    gap: 16px;
  }

  .field-item {
    min-width: 0;

    .field-label {
      display: block;
      font-size: $text-label;
      font-weight: $font-weight-medium;
      color: $text-secondary;
      margin-bottom: 6px;
    }

    .field-value {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 6px;
      font-size: 14px;
      color: $text-primary;
      line-height: 1.6;
      word-break: break-word;

      .empty-value {
        color: $text-placeholder;
        font-style: italic;
      }

      .inline-image {
        max-width: 100%;
        max-height: 200px;
        border-radius: $border-radius-base;
        border: 1px solid $border-color-light;
      }

      .value-tag {
        margin: 0;
      }

      .textarea-value {
        width: 100%;
        margin: 0;
        font-family: inherit;
        font-size: 14px;
        line-height: 1.6;
        white-space: pre-wrap;
        word-break: break-word;
      }
    }
  }

  .private-fields-notice {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 16px;
    margin-top: 16px;
    background: $warning-bg;
    border: 1px solid $warning-border;
    border-radius: $border-radius-base;
    color: $warning-text;
    font-size: 13px;
  }

  .tags-section {
    margin-top: 24px;
  }

  .tags-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .tag-item {
    font-size: 13px;
  }

  .meta-section {
    margin-top: 24px;
  }

  .meta-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
    gap: 12px;
  }

  .meta-item {
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;

    .meta-label {
      font-size: $text-caption;
      color: $text-secondary;
    }

    .meta-value {
      font-size: 14px;
      color: $text-primary;
      font-weight: 500;

      &.remind-overdue {
        color: $danger-text;
      }

      &.remind-soon {
        color: $warning-text;
      }
    }
  }
}

.image-preview-dialog {
  :deep(.el-dialog__body) {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0;
    overflow: hidden;
  }

  .preview-image {
    max-width: 100%;
    max-height: 90vh;
    object-fit: contain;
  }

  .preview-nav {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 16px;
    padding: 16px;
    color: $text-primary;
    font-size: $text-body;
  }
}

.loading-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
}

// 响应式
@media (max-width: 767px) {
  .record-detail-page {
    .detail-header {
      flex-direction: column;
      align-items: stretch;
      gap: 12px;
    }

    .detail-title h1 {
      font-size: 20px;
    }

    .fields-grid {
      grid-template-columns: 1fr;
    }

    .meta-grid {
      grid-template-columns: 1fr;
    }

    .gallery-grid {
      grid-template-columns: repeat(2, 1fr);
    }
  }
}

// 长辈模式
</style>

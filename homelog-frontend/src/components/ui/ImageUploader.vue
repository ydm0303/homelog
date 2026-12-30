<template>
  <div class="image-uploader">
    <el-upload
      v-model:file-list="imageList"
      class="upload-component"
      action="#"
      :http-request="handleUploadRequest"
      :on-preview="handlePreview"
      :on-remove="handleRemove"
      :on-success="handleSuccess"
      :on-error="handleError"
      :before-upload="beforeUpload"
      :limit="9"
      :on-exceed="handleExceed"
      list-type="picture-card"
      :disabled="disabled"
    >
      <el-icon v-if="imageList.length < 9"><Plus /></el-icon>
      <div v-else class="upload-limit">最多 9 张</div>
    </el-upload>

    <!-- 移动端拍照入口 -->
    <div class="mobile-camera" v-if="isMobile">
      <label class="camera-btn">
        <el-icon><Camera /></el-icon>
        <span>拍照</span>
        <input type="file" accept="image/*" capture="environment" @change="handleCameraCapture" hidden />
      </label>
    </div>
  </div>
</template>

<script setup lang="ts">
// 图片上传组件（从 DynamicFieldRenderer 的图片逻辑迁移）：
// el-upload + 移动端拍照入口，统一走 fileApi（axios 实例带 JWT），
// v-model 绑定服务端相对路径数组（/uploads/...）。
import { ref, watch } from 'vue'
import { Plus, Camera } from '@element-plus/icons-vue'
import { fileApi } from '@/api'
import { ElMessage } from 'element-plus'
import { resolveFileUrl } from '@/utils/file'
import { useIsMobile } from '@/composables/useMediaQuery'

const props = defineProps<{
  /** 服务端相对路径数组（允许 null/undefined：新增态或后端可能返回 null） */
  modelValue?: string[] | null
  /** 上传归属模块（FileController 按 moduleKey 存目录） */
  moduleKey: string
  disabled?: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string[]]
}>()

// el-upload 的文件列表，通过 v-model:file-list 与组件保持双向同步
// 每个文件上额外挂 serverPath（服务端相对路径）：file.url 是 blob 预览地址，移除时需要它回写
const imageList = ref<any[]>([])

// 移动端检测：<768px 显示拍照入口
const isMobile = useIsMobile()

// 外部值变化时同步文件列表（编辑回填 / 拍照回写）
watch(
  () => props.modelValue,
  (val) => {
    if (Array.isArray(val)) {
      imageList.value = val.map((url: string, idx: number) => ({
        uid: `img-${idx}`,
        name: `image-${idx}.jpg`,
        url: resolveFileUrl(url),
        serverPath: url,
        status: 'success'
      }))
    }
  },
  { immediate: true, deep: true }
)

function beforeUpload(file: File) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

// 用项目统一的 axios 实例上传，才会带上 JWT；el-upload 默认的 action 提交是裸 XHR
async function handleUploadRequest(options: any) {
  try {
    const response = await uploadImage(options.file)
    options.onSuccess(response)
  } catch (error) {
    options.onError(error as any)
  }
}

/** 上传图片，返回服务端相对路径 */
async function uploadImage(file: File): Promise<string> {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('moduleKey', props.moduleKey || '')

  const response = await fileApi.upload(formData)
  const url = response.data?.url
  if (!url) throw new Error('上传响应缺少 url')
  return url
}

function handleSuccess(response: any, file: any) {
  if (!response?.url) {
    ElMessage.error('上传失败：响应缺少 url')
    return
  }
  // 记在文件对象上，移除时用它回写（file.url 是 el-upload 生成的 blob 预览地址）
  file.serverPath = response.url
  const currentUrls = Array.isArray(props.modelValue) ? props.modelValue : []
  emit('update:modelValue', [...currentUrls, response.url])
  ElMessage.success('图片上传成功')
}

function handleError() {
  ElMessage.error('上传失败')
}

function handleRemove(_file: any, fileList: any[]) {
  emit(
    'update:modelValue',
    fileList
      .map((f: any) => f.serverPath)
      .filter((url: any): url is string => !!url)
  )
}

function handlePreview(_file: any) {
  // 预览由组件自动处理
}

function handleExceed() {
  ElMessage.warning('最多只能上传 9 张图片，已忽略多余文件')
}

// 移动端拍照
async function handleCameraCapture(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return

  try {
    const url = await uploadImage(file)
    const currentUrls = Array.isArray(props.modelValue) ? props.modelValue : []
    emit('update:modelValue', [...currentUrls, url])
    imageList.value = [
      ...imageList.value,
      {
        uid: `camera-${Date.now()}`,
        name: file.name,
        url: resolveFileUrl(url),
        serverPath: url,
        status: 'success'
      }
    ]
    ElMessage.success('图片上传成功')
  } catch {
    ElMessage.error('上传失败')
  } finally {
    // 允许重复选择同一张照片
    target.value = ''
  }
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.image-uploader {
  width: 100%;

  .upload-component {
    :deep(.el-upload-list__item) {
      width: 100px;
      height: 100px;

      .el-upload-list__item-thumbnail {
        width: 100%;
        height: 100%;
      }
    }

    :deep(.el-upload--picture-card) {
      width: 100px;
      height: 100px;
      border: 2px dashed $border-color;
      border-radius: $border-radius-base;
      transition: all 0.2s ease;

      &:hover {
        border-color: $primary-text;
      }

      .el-icon {
        font-size: $text-display;
        color: $text-placeholder;
      }
    }
  }

  .upload-limit {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100px;
    height: 100px;
    font-size: $text-caption;
    color: $text-placeholder;
  }

  .mobile-camera {
    margin-top: $spacing-md-soft;
  }

  .camera-btn {
    display: inline-flex;
    align-items: center;
    gap: $spacing-sm;
    padding: $spacing-sm $spacing-md;
    background: $primary-light-bg;
    border: 1px solid $primary-light-border;
    border-radius: $border-radius-base;
    color: $primary-text;
    font-size: $text-body;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      background: $primary-color;
      color: $card-bg;
    }

    el-icon {
      font-size: $icon-size-sm;
    }
  }
}

// 响应式
@media (max-width: 767px) {
  .image-uploader {
    :deep(.el-upload--picture-card) {
      width: 80px;
      height: 80px;
    }
  }
}
</style>

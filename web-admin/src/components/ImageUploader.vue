<template>
  <div class="uploader">
    <div class="pics">
      <div v-for="(url, idx) in urls" :key="url + idx" class="pic">
        <el-image :src="url" fit="cover" :preview-src-list="urls" :initial-index="idx" preview-teleported />
        <span class="remove" @click="remove(idx)"><el-icon><Close /></el-icon></span>
      </div>
      <el-upload
        v-if="urls.length < limit"
        :show-file-list="false"
        :http-request="doUpload"
        accept="image/*"
        multiple
      >
        <div class="add">
          <el-icon><Plus /></el-icon>
          <span>{{ uploading ? '上传中' : '上传图片' }}</span>
        </div>
      </el-upload>
    </div>
    <div class="tip">{{ tip }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { systemApi } from '../api'

const props = withDefaults(defineProps<{
  modelValue?: string | string[]
  limit?: number
  multiple?: boolean
  bizType?: string
  tip?: string
}>(), {
  limit: 1,
  multiple: false,
  bizType: 'common',
  tip: '支持 jpg/png/webp，单文件不超过 30MB'
})
const emit = defineEmits<{ 'update:modelValue': [value: string | string[]] }>()
const uploading = ref(false)

const urls = computed<string[]>(() => {
  if (!props.modelValue) return []
  return Array.isArray(props.modelValue) ? props.modelValue : [props.modelValue]
})

async function doUpload(options: any) {
  uploading.value = true
  try {
    const result: any = await systemApi.upload(options.file, props.bizType)
    const next = props.multiple ? [...urls.value, result.url] : [result.url]
    emit('update:modelValue', props.multiple ? next : next[0])
    ElMessage.success('上传成功')
  } finally {
    uploading.value = false
  }
}

function remove(index: number) {
  const next = urls.value.filter((_, i) => i !== index)
  emit('update:modelValue', props.multiple ? next : (next[0] || ''))
}
</script>

<style scoped>
.uploader { width: 100%; }
.pics { display: flex; flex-wrap: wrap; gap: 10px; }
.pic { width: 104px; height: 104px; border-radius: 6px; overflow: hidden; position: relative; border: 1px solid var(--line); background: #fff; }
.pic :deep(.el-image) { width: 100%; height: 100%; }
.remove { position: absolute; top: 4px; right: 4px; width: 20px; height: 20px; border-radius: 50%; background: rgba(15,23,42,.7); color: #fff; display: grid; place-items: center; cursor: pointer; font-size: 12px; }
.add { width: 104px; height: 104px; border: 1px dashed #c8d3e6; border-radius: 6px; display: flex; flex-direction: column; align-items: center; justify-content: center; color: var(--muted); gap: 6px; font-size: 12px; cursor: pointer; background: #fafcff; }
.add:hover { border-color: var(--brand); color: var(--brand); }
.tip { color: var(--muted); font-size: 12px; margin-top: 8px; }
</style>

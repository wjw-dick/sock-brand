<template>
  <div class="json-editor">
    <el-input v-model="text" type="textarea" :rows="rows" :placeholder="placeholder" @input="onInput" />
    <div class="row">
      <el-button size="small" text @click="format">格式化</el-button>
      <span :class="valid ? 'ok' : 'bad'">{{ valid ? 'JSON 格式正确' : error }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  modelValue?: string
  rows?: number
  placeholder?: string
}>(), { rows: 10, placeholder: '请输入 JSON' })
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const text = ref(props.modelValue || '')
const valid = ref(true)
const error = ref('')

watch(() => props.modelValue, (v) => {
  if (v !== text.value) text.value = v || ''
})

function onInput() {
  emit('update:modelValue', text.value)
  try {
    if (text.value.trim()) JSON.parse(text.value)
    valid.value = true
    error.value = ''
  } catch (e: any) {
    valid.value = false
    error.value = 'JSON 解析失败'
  }
}

function format() {
  try {
    text.value = JSON.stringify(JSON.parse(text.value), null, 2)
    emit('update:modelValue', text.value)
    valid.value = true
    error.value = ''
  } catch {
    valid.value = false
    error.value = 'JSON 解析失败'
  }
}
</script>

<style scoped>
.row { display: flex; align-items: center; gap: 12px; margin-top: 4px; }
.ok { color: var(--success); font-size: 12px; }
.bad { color: var(--danger); font-size: 12px; }
</style>

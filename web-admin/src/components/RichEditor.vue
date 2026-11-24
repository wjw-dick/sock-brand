<template>
  <div class="rich-editor">
    <Toolbar :editor="editorRef" :default-config="toolbarConfig" mode="default" class="toolbar" />
    <Editor v-model="html" :default-config="editorConfig" mode="default" class="editor-body"
            @on-created="onCreated" />
  </div>
</template>

<script setup lang="ts">
import '@wangeditor/editor/dist/css/style.css'
import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { systemApi } from '../api'

const props = withDefaults(defineProps<{ modelValue?: string; height?: number; placeholder?: string }>(), {
  height: 360,
  placeholder: '请输入富文本内容，支持粘贴图片自动上传'
})
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const editorRef = shallowRef()
const html = ref(props.modelValue || '')

watch(() => props.modelValue, (v) => {
  if (v !== html.value) html.value = v || ''
})
watch(html, (v) => emit('update:modelValue', v))

const toolbarConfig = {
  excludeKeys: ['group-video', 'fullScreen']
}

const editorConfig = {
  placeholder: props.placeholder,
  MENU_CONF: {
    uploadImage: {
      async customUpload(file: File, insertFn: (url: string, alt?: string, href?: string) => void) {
        const result: any = await systemApi.upload(file, 'article')
        insertFn(result.url, '', result.url)
      }
    }
  }
}

function onCreated(editor: any) {
  editorRef.value = editor
}

onBeforeUnmount(() => {
  editorRef.value?.destroy()
})
</script>

<style scoped>
.rich-editor { border: 1px solid var(--line); border-radius: 6px; overflow: hidden; }
.toolbar { border-bottom: 1px solid var(--line); }
.editor-body { height: v-bind('props.height + "px"'); overflow-y: hidden; }
</style>

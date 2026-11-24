﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="图文草稿箱" sub="标题必填、作者、原文地址、封面 900×383、摘要、富文本；多图文合成">
      <template #actions>
        <el-button type="primary" @click="openDraft()">新建图文</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="公众号" style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column prop="mediaId" label="草稿 ID" width="220" />
        <el-table-column label="标题" min-width="260">
          <template #default="{ row }">{{ firstTitle(row.articles) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110" />
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ dt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'PUBLISHED'" text type="success" size="small" @click="publish(row)">发表</el-button>
            <span v-else class="muted">已发表</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" title="新建图文" width="860px" top="4vh">
      <el-form :model="dialog.form" label-width="90px">
        <el-form-item label="标题"><el-input v-model="dialog.form.title" /></el-form-item>
        <div class="grid grid-2">
          <el-form-item label="作者"><el-input v-model="dialog.form.author" /></el-form-item>
          <el-form-item label="原文地址"><el-input v-model="dialog.form.sourceUrl" /></el-form-item>
        </div>
        <el-form-item label="摘要"><el-input v-model="dialog.form.digest" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="封面">
          <ImageUploader v-model="dialog.form.cover" biz-type="mp-draft" />
          <div class="form-tip">建议尺寸 900×383</div>
        </el-form-item>
        <el-form-item label="正文">
          <RichEditor v-model="dialog.form.content" :height="320" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存草稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import ImageUploader from '../../../components/ImageUploader.vue'
import RichEditor from '../../../components/RichEditor.vue'
import { mpApi } from '../../../api'
import { dt } from '../../../utils/format'

const accounts = ref<any[]>([])
const appId = ref('')
const rows = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

function firstTitle(articles: string) {
  try {
    const list = JSON.parse(articles || '[]')
    return list[0]?.title || '未命名图文'
  } catch {
    return '未命名图文'
  }
}

async function load() {
  rows.value = await mpApi.drafts(appId.value) as any[]
}

function openDraft() {
  dialog.form = { title: '', author: '孔雀鸟编辑部', sourceUrl: '', digest: '', cover: '', content: '<p></p>' }
  dialog.visible = true
}

async function save() {
  if (!dialog.form.title) {
    ElMessage.warning('标题必填')
    return
  }
  const articles = JSON.stringify([{
    title: dialog.form.title,
    author: dialog.form.author,
    digest: dialog.form.digest,
    cover: dialog.form.cover,
    content: dialog.form.content,
    sourceUrl: dialog.form.sourceUrl
  }])
  await mpApi.saveDraft({ appId: appId.value, articles })
  ElMessage.success('草稿已保存')
  dialog.visible = false
  load()
}

async function publish(row: any) {
  const result: any = await mpApi.publishDraft(row.id)
  ElMessage.success('发表成功：' + result.articleTitle)
  load()
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || ''
  load()
})
</script>


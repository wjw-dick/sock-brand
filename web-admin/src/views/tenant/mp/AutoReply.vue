﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="自动回复" sub="关注时 / 消息 / 关键词三 tab；完全匹配与半匹配；6 类回复体；同场景唯一">
      <template #actions>
        <el-button type="primary" @click="open()">新增回复</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="公众号" style="width: 240px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name" :value="a.appId" />
        </el-select>
      </div>
      <el-tabs v-model="scene" @tab-change="load">
        <el-tab-pane label="关注时回复" name="SUBSCRIBE" />
        <el-tab-pane label="消息回复" name="MESSAGE" />
        <el-tab-pane label="关键词回复" name="KEYWORD" />
      </el-tabs>
      <el-table :data="rows" stripe border>
        <el-table-column prop="matchType" label="匹配" width="100">
          <template #default="{ row }">{{ row.matchType === 'EXACT' ? '完全匹配' : '半匹配' }}</template>
        </el-table-column>
        <el-table-column prop="keyword" label="关键词" width="160" />
        <el-table-column prop="replyType" label="回复类型" width="110" />
        <el-table-column prop="content" label="回复内容" min-width="300" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="open(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑回复' : '新增回复'" width="580px">
      <el-form :model="dialog.form" label-width="100px">
        <el-form-item label="场景">
          <el-radio-group v-model="dialog.form.scene">
            <el-radio-button value="SUBSCRIBE">关注时</el-radio-button>
            <el-radio-button value="MESSAGE">消息</el-radio-button>
            <el-radio-button value="KEYWORD">关键词</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="dialog.form.scene === 'KEYWORD'" label="匹配方式">
          <el-radio-group v-model="dialog.form.matchType">
            <el-radio-button value="EXACT">完全匹配</el-radio-button>
            <el-radio-button value="HALF">半匹配</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="dialog.form.scene === 'KEYWORD'" label="关键词">
          <el-input v-model="dialog.form.keyword" />
        </el-form-item>
        <el-form-item label="回复类型">
          <el-select v-model="dialog.form.replyType" style="width: 100%">
            <el-option label="文本" value="TEXT" />
            <el-option label="图片" value="IMAGE" />
            <el-option label="语音" value="VOICE" />
            <el-option label="视频" value="VIDEO" />
            <el-option label="图文" value="NEWS" />
            <el-option label="音乐" value="MUSIC" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容"><el-input v-model="dialog.form.content" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import StatusTag from '../../../components/StatusTag.vue'
import { mpApi } from '../../../api'

const accounts = ref<any[]>([])
const appId = ref('')
const scene = ref('SUBSCRIBE')
const rows = ref<any[]>([])
const dialog = reactive({ visible: false, form: {} as any })

async function load() {
  const all: any[] = await mpApi.autoReplies(appId.value) as any[]
  rows.value = all.filter((r) => r.scene === scene.value)
}

function open(row?: any) {
  dialog.form = row ? { ...row } : {
    appId: appId.value, scene: scene.value, matchType: 'HALF', keyword: '',
    replyType: 'TEXT', content: '', status: 'active'
  }
  dialog.visible = true
}

async function save() {
  await mpApi.saveAutoReply(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm('确认删除该自动回复？', '删除确认', { type: 'warning' })
  await mpApi.deleteAutoReply(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || ''
  load()
})
</script>


<template>
  <div class="page">
    <PageHeader title="平台公告" sub="按全部租户 / 套餐 / 指定租户定向推送，支持已读统计">
      <template #actions>
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新建公告</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="title" label="标题" min-width="240" />
        <el-table-column prop="targetType" label="推送范围" width="110">
          <template #default="{ row }">{{ targetLabel(row.targetType) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ dt(row.publishAt) }}</template>
        </el-table-column>
        <el-table-column prop="readCount" label="已读" width="80" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="edit(row)">编辑</el-button>
            <el-button text type="primary" size="small" @click="readStats(row)">已读统计</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑公告' : '新建公告'" width="680px">
      <el-form :model="dialog.form" label-width="100px">
        <el-form-item label="标题" required><el-input v-model="dialog.form.title" /></el-form-item>
        <el-form-item label="推送范围">
          <el-radio-group v-model="dialog.form.targetType">
            <el-radio-button value="ALL">全部租户</el-radio-button>
            <el-radio-button value="TENANT">指定租户</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="dialog.form.targetType === 'TENANT'" label="租户 ID">
          <el-input v-model="dialog.form.targetIds" placeholder="多个用英文逗号分隔" />
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="dialog.form.content" type="textarea" :rows="7" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="dialog.form.status">
            <el-radio-button value="DRAFT">草稿</el-radio-button>
            <el-radio-button value="PUBLISHED">立即发布</el-radio-button>
          </el-radio-group>
        </el-form-item>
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
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { platformApi } from '../../api'
import { dt } from '../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20 })
const dialog = reactive({ visible: false, form: {} as any })

function targetLabel(t: string) {
  return t === 'TENANT' ? '指定租户' : t === 'PLAN' ? '按套餐' : '全部租户'
}

async function load() {
  loading.value = true
  try {
    const data: any = await platformApi.announcements(query)
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  dialog.form = { title: '', content: '', targetType: 'ALL', targetIds: '', status: 'PUBLISHED' }
  dialog.visible = true
}

function edit(row: any) {
  dialog.form = { ...row }
  dialog.visible = true
}

async function save() {
  if (!dialog.form.title || !dialog.form.content) {
    ElMessage.warning('请填写标题与内容')
    return
  }
  await platformApi.saveAnnouncement(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除确认', { type: 'warning' })
  await platformApi.deleteAnnouncement(row.id)
  ElMessage.success('已删除')
  load()
}

async function readStats(row: any) {
  const stats: any = await platformApi.announcementReadStats(row.id)
  ElMessageBox.alert(
    `租户总数：${stats.total}<br/>已读：${stats.read}<br/>未读：${stats.unread}`,
    `「${row.title}」已读统计`, { dangerouslyUseHTMLString: true }
  )
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

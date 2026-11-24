<template>
  <div class="page">
    <PageHeader title="文章资讯" sub="品牌故事、工艺科普、选购与尺码指南、资讯；富文本 + 中英双语 + 定时发布">
      <template #actions>
        <el-button type="primary" @click="openArticle()">新建文章</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="query.articleType" placeholder="类型" clearable style="width: 150px">
          <el-option label="品牌故事" value="STORY" />
          <el-option label="工艺科普" value="CRAFT" />
          <el-option label="选购指南" value="GUIDE" />
          <el-option label="尺码指南" value="SIZE_GUIDE" />
          <el-option label="资讯" value="NEWS" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="标题" clearable style="width: 200px" />
        <el-button type="primary" @click="load">查询</el-button>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column label="封面" width="80">
          <template #default="{ row }">
            <el-image v-if="row.cover" :src="row.cover" fit="cover" style="width: 52px; height: 40px; border-radius: 4px" />
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="260" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ typeLabel(row.articleType) }}</template>
        </el-table-column>
        <el-table-column prop="author" label="作者" width="110" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ dt(row.publishAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openArticle(row)">编辑</el-button>
            <el-button v-if="row.status !== 'PUBLISHED'" text type="success" size="small" @click="publish(row)">发布</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑文章' : '新建文章'" width="900px" top="4vh">
      <el-form :model="dialog.form" label-width="90px">
        <div class="grid grid-2">
          <el-form-item label="中文标题"><el-input v-model="dialog.form.title" /></el-form-item>
          <el-form-item label="英文标题"><el-input v-model="dialog.form.titleEn" /></el-form-item>
          <el-form-item label="类型">
            <el-select v-model="dialog.form.articleType" style="width: 100%">
              <el-option label="品牌故事" value="STORY" />
              <el-option label="工艺科普" value="CRAFT" />
              <el-option label="选购指南" value="GUIDE" />
              <el-option label="尺码指南" value="SIZE_GUIDE" />
              <el-option label="资讯" value="NEWS" />
            </el-select>
          </el-form-item>
          <el-form-item label="作者"><el-input v-model="dialog.form.author" /></el-form-item>
        </div>
        <el-form-item label="封面">
          <ImageUploader v-model="dialog.form.cover" biz-type="article" />
        </el-form-item>
        <el-form-item label="摘要"><el-input v-model="dialog.form.summary" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="English Summary"><el-input v-model="dialog.form.summaryEn" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="正文">
          <el-tabs v-model="lang" style="width: 100%">
            <el-tab-pane label="中文" name="zh">
              <RichEditor v-model="dialog.form.content" :height="340" />
            </el-tab-pane>
            <el-tab-pane label="English" name="en">
              <RichEditor v-model="dialog.form.contentEn" :height="340" placeholder="English content" />
            </el-tab-pane>
          </el-tabs>
        </el-form-item>
        <div class="grid grid-2">
          <el-form-item label="SEO 标题"><el-input v-model="dialog.form.seoTitle" /></el-form-item>
          <el-form-item label="SEO 关键词"><el-input v-model="dialog.form.seoKeywords" /></el-form-item>
        </div>
        <el-form-item label="SEO 描述"><el-input v-model="dialog.form.seoDescription" /></el-form-item>
        <el-form-item label="发布状态">
          <el-radio-group v-model="dialog.form.status">
            <el-radio-button value="DRAFT">草稿</el-radio-button>
            <el-radio-button value="PUBLISHED">发布</el-radio-button>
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
import ImageUploader from '../../components/ImageUploader.vue'
import RichEditor from '../../components/RichEditor.vue'
import { cmsApi } from '../../api'
import { dt } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const lang = ref('zh')
const query = reactive({ page: 1, size: 20, articleType: '', status: '', keyword: '' })
const dialog = reactive({ visible: false, form: {} as any })

function typeLabel(t: string) {
  return { STORY: '品牌故事', CRAFT: '工艺科普', GUIDE: '选购指南', SIZE_GUIDE: '尺码指南', NEWS: '资讯' }[t] || t
}

async function load() {
  const data: any = await cmsApi.articles({
    page: query.page, size: query.size,
    articleType: query.articleType || undefined, status: query.status || undefined,
    keyword: query.keyword || undefined
  })
  rows.value = data.list
  total.value = data.total
}

function openArticle(row?: any) {
  dialog.form = row ? { ...row } : {
    articleType: 'NEWS', title: '', titleEn: '', summary: '', summaryEn: '',
    content: '<p></p>', contentEn: '<p></p>', cover: '', author: '孔雀鸟编辑部',
    status: 'DRAFT', seoTitle: '', seoKeywords: '', seoDescription: ''
  }
  dialog.visible = true
}

async function save() {
  if (!dialog.form.title) {
    ElMessage.warning('请填写标题')
    return
  }
  await cmsApi.saveArticle(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function publish(row: any) {
  await cmsApi.publishArticle(row.id)
  ElMessage.success('已发布')
  load()
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除文章「${row.title}」？`, '删除确认', { type: 'warning' })
  await cmsApi.deleteArticle(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

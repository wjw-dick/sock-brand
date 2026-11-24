﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="商品列表" sub="SPU 建档、SKU 矩阵、标识合规校验与分渠道上下架">
      <template #actions>
        <el-button type="primary" @click="$router.push('/tenant/product/edit')"><el-icon><Plus /></el-icon>新建商品</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="款号 / 品名" clearable style="width: 220px" @keyup.enter="load" />
        <el-tree-select v-model="query.categoryId" :data="categories" :props="{ label: 'name', value: 'id', children: 'children' }"
                        check-strictly clearable placeholder="分类" style="width: 170px" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已上架" value="ON_SHELF" />
          <el-option label="已下架" value="OFF_SHELF" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 款</span>
      </div>

      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column label="图片" width="82">
          <template #default="{ row }">
            <el-image v-if="row.mainImage" :src="row.mainImage" fit="cover" class="thumb" :preview-src-list="[row.mainImage]" preview-teleported />
            <div v-else class="thumb empty">无图</div>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="280">
          <template #default="{ row }">
            <div class="name">{{ row.name }}</div>
            <div class="sub mono">{{ row.spuNo }} · {{ row.needleCount || '-' }} 针 · {{ row.craft || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column label="售价" width="140">
          <template #default="{ row }">
            <span v-if="Number(row.minPrice) === Number(row.maxPrice)">¥ {{ money(row.minPrice) }}</span>
            <span v-else>¥ {{ money(row.minPrice) }} - {{ money(row.maxPrice) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="skuCount" label="SKU" width="70" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :value="row.status" type="product" /></template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="$router.push(`/tenant/product/edit/${row.id}`)">编辑</el-button>
            <el-button v-if="row.status !== 'ON_SHELF'" text type="success" size="small" @click="publish(row)">上架</el-button>
            <el-button v-else text type="warning" size="small" @click="offShelf(row)">下架</el-button>
            <el-button text size="small" @click="checkCompliance(row)">合规</el-button>
            <el-button text size="small" @click="showHangtag(row)">吊牌</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="compliance.visible" title="标识合规校验" width="560px">
      <div v-if="compliance.data">
        <el-alert :type="compliance.data.canPublish ? 'success' : 'error'" :closable="false"
                  :title="compliance.data.canPublish ? '标识要素完整，可上架' : '存在阻断项，禁止上架'" />
        <el-descriptions :column="2" border style="margin-top: 14px">
          <el-descriptions-item label="纤维合计">{{ compliance.data.fiberTotal }}%</el-descriptions-item>
          <el-descriptions-item label="SKU 数">{{ compliance.data.skuCount }}</el-descriptions-item>
        </el-descriptions>
        <ul v-if="compliance.data.issues?.length" class="issue-list">
          <li v-for="issue in compliance.data.issues" :key="issue">{{ issue }}</li>
        </ul>
      </div>
    </el-dialog>

    <el-dialog v-model="hangtag.visible" title="吊牌与合规文案（中英）" width="760px">
      <div class="grid grid-2" v-if="hangtag.data">
        <div>
          <div class="section-title">中文</div>
          <div class="code-block">{{ hangtag.data.textZh }}</div>
        </div>
        <div>
          <div class="section-title">English</div>
          <div class="code-block">{{ hangtag.data.textEn }}</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="downloadHangtag">下载 TXT</el-button>
        <el-button type="primary" @click="hangtag.visible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import StatusTag from '../../../components/StatusTag.vue'
import { productApi } from '../../../api'
import { money } from '../../../utils/format'

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const categories = ref<any[]>([])
const query = reactive({ page: 1, size: 20, keyword: '', status: '', categoryId: null as any })
const compliance = reactive({ visible: false, data: null as any })
const hangtag = reactive({ visible: false, data: null as any, name: '' })

async function load() {
  loading.value = true
  try {
    const data: any = await productApi.page({
      page: query.page, size: query.size, keyword: query.keyword || undefined,
      status: query.status || undefined, categoryId: query.categoryId || undefined
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function publish(row: any) {
  await productApi.publish(row.id)
  ElMessage.success('上架成功')
  load()
}

async function offShelf(row: any) {
  await productApi.offShelf(row.id)
  ElMessage.success('已下架')
  load()
}

async function checkCompliance(row: any) {
  compliance.data = await productApi.compliance(row.id)
  compliance.visible = true
}

async function showHangtag(row: any) {
  hangtag.data = await productApi.hangtag(row.id)
  hangtag.name = row.name
  hangtag.visible = true
}

function downloadHangtag() {
  const text = `【中文】\n${hangtag.data.textZh}\n\n【English】\n${hangtag.data.textEn}`
  const blob = new Blob([text], { type: 'text/plain;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `${hangtag.name}-吊牌合规文案.txt`
  a.click()
  URL.revokeObjectURL(a.href)
}

async function remove(row: any) {
  await ElMessageBox.confirm(`确认删除「${row.name}」？已上架商品需先下架。`, '删除确认', { type: 'warning' })
  await productApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  categories.value = await productApi.categories() as any[]
  load()
})
</script>

<style scoped>
.thumb { width: 54px; height: 54px; border-radius: 6px; border: 1px solid var(--line); }
.thumb.empty { display: grid; place-items: center; color: var(--muted); font-size: 11px; background: #fafbfd; }
.name { font-weight: 600; margin-bottom: 4px; }
.sub { font-size: 11px; color: var(--muted); }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.issue-list { color: var(--danger); line-height: 2; margin: 14px 0 0; padding-left: 18px; }
</style>


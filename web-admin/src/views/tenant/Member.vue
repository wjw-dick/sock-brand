<template>
  <div class="page">
    <PageHeader title="会员列表" sub="UnionID 去重、等级积分、尺码档案、评价审核">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="会员" name="members">
          <div class="toolbar">
            <el-input v-model="query.keyword" placeholder="昵称 / UnionID" clearable style="width: 220px" />
            <el-button type="primary" @click="loadMembers">查询</el-button>
            <div class="grow" />
            <span class="muted">共 {{ total }} 位会员</span>
          </div>
          <el-table :data="members" stripe border>
            <el-table-column label="头像" width="70">
              <template #default="{ row }">
                <el-avatar :src="row.avatar" :size="36">{{ (row.nickname || '客').slice(0, 1) }}</el-avatar>
              </template>
            </el-table-column>
            <el-table-column prop="nickname" label="昵称" width="140" />
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column prop="unionId" label="UnionID" min-width="160" show-overflow-tooltip />
            <el-table-column prop="level" label="等级" width="100" />
            <el-table-column prop="points" label="积分" width="90" />
            <el-table-column prop="footLength" label="脚长 cm" width="100" />
            <el-table-column prop="shoeSize" label="鞋码" width="80" />
            <el-table-column prop="couponCount" label="可用券" width="90" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><StatusTag :value="row.status" /></template>
            </el-table-column>
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openPoints(row)">调整积分</el-button>
                <el-button text size="small" @click="toggle(row)">{{ row.status === 'active' ? '停用' : '启用' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                           layout="total, prev, pager, next" @change="loadMembers" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="评价审核" name="reviews">
          <div class="toolbar">
            <el-select v-model="reviewQuery.status" placeholder="状态" clearable style="width: 140px">
              <el-option label="待审核" value="PENDING" />
              <el-option label="展示中" value="SHOW" />
              <el-option label="已隐藏" value="HIDDEN" />
            </el-select>
            <el-button type="primary" @click="loadReviews">查询</el-button>
          </div>
          <el-table :data="reviews" stripe border>
            <el-table-column prop="spuName" label="商品" min-width="180" />
            <el-table-column prop="memberNickname" label="会员" width="120" />
            <el-table-column prop="rating" label="评分" width="80" />
            <el-table-column prop="content" label="内容" min-width="240" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button v-if="row.status !== 'SHOW'" text type="success" size="small" @click="auditReview(row, 'SHOW')">通过</el-button>
                <el-button v-if="row.status !== 'HIDDEN'" text type="warning" size="small" @click="auditReview(row, 'HIDDEN')">隐藏</el-button>
                <el-button text type="primary" size="small" @click="replyReview(row)">回复</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="pointsDialog.visible" title="调整积分" width="420px">
      <el-form label-width="90px">
        <el-form-item label="会员">{{ pointsDialog.nickname }}</el-form-item>
        <el-form-item label="积分变动"><el-input-number v-model="pointsDialog.points" :min="-100000" :max="100000" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="pointsDialog.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pointsDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="savePoints">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { memberApi } from '../../api'

const tab = ref('members')
const members = ref<any[]>([])
const reviews = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '' })
const reviewQuery = reactive({ status: '' })
const pointsDialog = reactive({ visible: false, id: 0, nickname: '', points: 0, remark: '运营调整' })

async function loadAll() {
  await Promise.all([loadMembers(), loadReviews()])
}

async function loadMembers() {
  const data: any = await memberApi.page({ page: query.page, size: query.size, keyword: query.keyword || undefined })
  members.value = data.list
  total.value = data.total
}

async function loadReviews() {
  const data: any = await memberApi.reviews({ page: 1, size: 100, status: reviewQuery.status || undefined })
  reviews.value = data.list
}

function openPoints(row: any) {
  pointsDialog.id = row.id
  pointsDialog.nickname = row.nickname
  pointsDialog.points = 0
  pointsDialog.remark = '运营调整'
  pointsDialog.visible = true
}

async function savePoints() {
  await memberApi.adjustPoints(pointsDialog.id, { points: pointsDialog.points, remark: pointsDialog.remark })
  ElMessage.success('积分已调整')
  pointsDialog.visible = false
  loadMembers()
}

async function toggle(row: any) {
  await memberApi.status(row.id, row.status === 'active' ? 'inactive' : 'active')
  ElMessage.success('已更新')
  loadMembers()
}

async function auditReview(row: any, status: string) {
  await memberApi.auditReview(row.id, status)
  ElMessage.success('已更新')
  loadReviews()
}

async function replyReview(row: any) {
  const { value } = await ElMessageBox.prompt('回复内容', '回复评价', { inputValue: '感谢反馈，我们会持续改进。' })
  await memberApi.replyReview(row.id, value)
  ElMessage.success('已回复')
  loadReviews()
}

onMounted(loadAll)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

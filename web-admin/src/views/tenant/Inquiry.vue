<template>
  <div class="page">
    <PageHeader title="OEM 询盘" sub="官网与批发表单线索池：报价、打样、跟进、转批发订单全流程留痕">
      <template #actions>
        <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="query.type" placeholder="询盘类型" clearable style="width: 140px">
          <el-option label="OEM/ODM" value="OEM" />
          <el-option label="批发" value="WHOLESALE" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 140px">
          <el-option label="新线索" value="NEW" />
          <el-option label="已报价" value="QUOTED" />
          <el-option label="打样中" value="SAMPLING" />
          <el-option label="已成交" value="WON" />
          <el-option label="流失" value="LOST" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <div class="grow" />
        <span class="muted">共 {{ total }} 条</span>
      </div>
      <el-table :data="rows" stripe border>
        <el-table-column prop="inquiry.inquiryNo" label="询盘编号" width="180" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">{{ row.inquiry.type }}</template>
        </el-table-column>
        <el-table-column prop="inquiry.contactName" label="联系人" width="110" />
        <el-table-column prop="inquiry.company" label="公司" width="180" />
        <el-table-column prop="inquiry.phone" label="电话" width="130" />
        <el-table-column prop="inquiry.status" label="状态" width="100" />
        <el-table-column label="报价 / 打样" width="120">
          <template #default="{ row }">{{ row.quotes?.length || 0 }} / {{ row.samples?.length || 0 }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ dt(row.inquiry.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="showDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-drawer v-model="detail.visible" title="询盘详情" size="680px">
      <div v-if="detail.data">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="编号">{{ detail.data.inquiry.inquiryNo }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ detail.data.inquiry.type }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detail.data.inquiry.contactName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ detail.data.inquiry.phone }}</el-descriptions-item>
          <el-descriptions-item label="公司">{{ detail.data.inquiry.company }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ detail.data.inquiry.email }}</el-descriptions-item>
          <el-descriptions-item label="需求" :span="2">{{ detail.data.inquiry.requirement }}</el-descriptions-item>
        </el-descriptions>

        <div class="section-title">跟进</div>
        <el-form label-width="90px">
          <el-form-item label="状态">
            <el-select v-model="detail.status" style="width: 200px">
              <el-option label="新线索" value="NEW" />
              <el-option label="已报价" value="QUOTED" />
              <el-option label="打样中" value="SAMPLING" />
              <el-option label="已成交" value="WON" />
              <el-option label="流失" value="LOST" />
            </el-select>
          </el-form-item>
          <el-form-item label="跟进备注"><el-input v-model="detail.remark" type="textarea" :rows="2" /></el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveFollow">保存跟进</el-button>
            <el-button @click="openQuote">新增报价</el-button>
            <el-button @click="openSample">新增打样</el-button>
            <el-button type="success" @click="openConvert">转批发订单</el-button>
          </el-form-item>
        </el-form>

        <div class="section-title">报价记录</div>
        <el-table :data="detail.data.quotes" size="small" border>
          <el-table-column prop="quoteNo" label="报价单号" width="170" />
          <el-table-column label="金额" width="120">
            <template #default="{ row }">¥ {{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="detail" label="明细" />
          <el-table-column prop="status" label="状态" width="90" />
        </el-table>
        <div class="section-title">打样记录</div>
        <el-table :data="detail.data.samples" size="small" border>
          <el-table-column prop="sampleNo" label="打样单号" width="170" />
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column prop="feedback" label="反馈" />
        </el-table>
      </div>
    </el-drawer>

    <el-dialog v-model="quoteDialog.visible" title="新增报价" width="480px">
      <el-form :model="quoteDialog.form" label-width="90px">
        <el-form-item label="金额"><el-input-number v-model="quoteDialog.form.amount" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="有效期（天）"><el-input-number v-model="quoteDialog.form.validDays" :min="1" /></el-form-item>
        <el-form-item label="明细"><el-input v-model="quoteDialog.form.detail" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="quoteDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveQuote">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="sampleDialog.visible" title="新增打样" width="480px">
      <el-form :model="sampleDialog.form" label-width="90px">
        <el-form-item label="状态">
          <el-select v-model="sampleDialog.form.status" style="width: 100%">
            <el-option label="计划中" value="PLANNED" />
            <el-option label="已寄出" value="SENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="反馈"><el-input v-model="sampleDialog.form.feedback" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sampleDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveSample">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="convertDialog.visible" title="询盘转批发订单" width="700px">
      <el-form label-width="100px">
        <el-form-item label="商品明细">
          <el-table :data="convertDialog.items" size="small" border>
            <el-table-column label="SKU ID" width="150">
              <template #default="{ row }"><el-input-number v-model="row.skuId" :min="1" size="small" /></template>
            </el-table-column>
            <el-table-column label="数量" width="130">
              <template #default="{ row }"><el-input-number v-model="row.qty" :min="1" size="small" /></template>
            </el-table-column>
            <el-table-column>
              <template #default="{ $index }">
                <el-button text type="danger" size="small" @click="convertDialog.items.splice($index, 1)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button size="small" style="margin-top: 8px" @click="convertDialog.items.push({ skuId: 1, qty: 100 })">添加</el-button>
        </el-form-item>
        <el-form-item label="收货人"><el-input v-model="convertDialog.receiverName" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="convertDialog.phone" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="convertDialog.address" /></el-form-item>
        <div class="form-tip">转单会校验批发起订量（默认 100 双）与可售量，并生成批发订单。</div>
      </el-form>
      <template #footer>
        <el-button @click="convertDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="doConvert">转订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { cmsApi } from '../../api'
import { dt, money } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, type: '', status: '' })
const detail = reactive({ visible: false, data: null as any, status: '', remark: '' })
const quoteDialog = reactive({ visible: false, form: {} as any })
const sampleDialog = reactive({ visible: false, form: {} as any })
const convertDialog = reactive({ visible: false, inquiryId: 0, items: [] as any[], receiverName: '', phone: '', address: '' })

async function load() {
  const data: any = await cmsApi.inquiries({
    page: query.page, size: query.size, type: query.type || undefined, status: query.status || undefined
  })
  rows.value = data.list
  total.value = data.total
}

async function showDetail(row: any) {
  detail.data = row
  detail.status = row.inquiry.status
  detail.remark = row.inquiry.followRemark || ''
  detail.visible = true
}

async function saveFollow() {
  await cmsApi.updateInquiry(detail.data.inquiry.id, { status: detail.status, followRemark: detail.remark })
  ElMessage.success('跟进已保存')
  load()
}

function openQuote() {
  quoteDialog.form = { amount: 0, validDays: 30, detail: '' }
  quoteDialog.visible = true
}

async function saveQuote() {
  await cmsApi.quoteInquiry(detail.data.inquiry.id, quoteDialog.form)
  ElMessage.success('报价已保存')
  quoteDialog.visible = false
  detail.visible = false
  load()
}

function openSample() {
  sampleDialog.form = { status: 'PLANNED', feedback: '' }
  sampleDialog.visible = true
}

async function saveSample() {
  await cmsApi.sampleInquiry(detail.data.inquiry.id, sampleDialog.form)
  ElMessage.success('打样记录已保存')
  sampleDialog.visible = false
  detail.visible = false
  load()
}

function openConvert() {
  convertDialog.inquiryId = detail.data.inquiry.id
  convertDialog.items = [{ skuId: 1, qty: 100 }]
  convertDialog.receiverName = detail.data.inquiry.contactName || ''
  convertDialog.phone = detail.data.inquiry.phone || ''
  convertDialog.address = ''
  convertDialog.visible = true
}

async function doConvert() {
  await cmsApi.convertInquiry(convertDialog.inquiryId, {
    items: convertDialog.items,
    receiverName: convertDialog.receiverName,
    receiverPhone: convertDialog.phone,
    receiverAddress: convertDialog.address
  })
  ElMessage.success('已转为批发订单')
  convertDialog.visible = false
  detail.visible = false
  load()
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

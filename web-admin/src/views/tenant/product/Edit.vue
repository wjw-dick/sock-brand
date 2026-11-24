﻿﻿﻿<template>
  <div class="page">
    <PageHeader :title="spu.id ? '编辑商品' : '新建商品'"
                :sub="spu.id ? `款号 ${spu.spuNo} · 修改后请重新校验标识要素` : '先完成基础信息与标识要素，再生成 SKU 矩阵并上架'">
      <template #actions>
        <el-button @click="$router.push('/tenant/product')">返回列表</el-button>
        <el-button :loading="saving" @click="save(false)">保存草稿</el-button>
        <el-button type="primary" :loading="saving" @click="saveAndPublish">校验并上架</el-button>
      </template>
    </PageHeader>

    <div class="split">
      <div>
        <div class="card">
          <el-tabs v-model="tab">
            <el-tab-pane label="基础信息" name="basic">
              <el-form :model="spu" label-width="110px">
                <div class="grid grid-2">
                  <el-form-item label="商品名称" required><el-input v-model="spu.name" /></el-form-item>
                  <el-form-item label="英文名称"><el-input v-model="spu.nameEn" /></el-form-item>
                  <el-form-item label="分类" required>
                    <el-tree-select v-model="spu.categoryId" :data="categories"
                                    :props="{ label: 'name', value: 'id', children: 'children' }"
                                    check-strictly style="width: 100%" />
                  </el-form-item>
                  <el-form-item label="号型/规格" required>
                    <el-input v-model="spu.spec" placeholder="如 S-XL / 6 色，或 均码" />
                  </el-form-item>
                  <el-form-item label="针数">
                    <el-select v-model="spu.needleCount" style="width: 100%">
                      <el-option label="144 针" value="144" />
                      <el-option label="168 针" value="168" />
                      <el-option label="200 针" value="200" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="工艺"><el-input v-model="spu.craft" placeholder="无骨缝 / 手工对目 / 毛圈加厚" /></el-form-item>
                  <el-form-item label="材质"><el-input v-model="spu.material" placeholder="精梳棉 / 羊毛混纺" /></el-form-item>
                  <el-form-item label="厚度">
                    <el-select v-model="spu.thickness" style="width: 100%">
                      <el-option label="轻薄" value="轻薄" />
                      <el-option label="常规" value="常规" />
                      <el-option label="加厚" value="加厚" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="适用季节">
                    <el-select v-model="spu.season" clearable style="width: 100%">
                      <el-option label="春季" value="春季" />
                      <el-option label="夏季" value="夏季" />
                      <el-option label="秋季" value="秋季" />
                      <el-option label="冬季" value="冬季" />
                      <el-option label="四季" value="四季" />
                      <el-option label="春秋" value="春秋" />
                      <el-option label="秋冬" value="秋冬" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="适用场景"><el-input v-model="spu.scene" placeholder="日常通勤 / 运动 / 婴童" /></el-form-item>
                  <el-form-item label="产地"><el-input v-model="spu.origin" /></el-form-item>
                  <el-form-item label="品牌"><el-input v-model="spu.brand" /></el-form-item>
                </div>
                <el-form-item label="商品卖点 / 描述">
                  <el-input v-model="spu.description" type="textarea" :rows="4"
                            placeholder="描述工艺、场景与穿着体验；抗菌/防臭/除螨等功效宣称必须绑定检测报告" />
                  <div class="form-tip">功效宣称必须绑定检测报告编号与机构，否则保存时不会阻断，但上架会被拦截。</div>
                </el-form-item>
                <el-form-item label="英文描述">
                  <el-input v-model="spu.descriptionEn" type="textarea" :rows="3" />
                </el-form-item>
              </el-form>
            </el-tab-pane>

            <el-tab-pane label="标识与合规" name="compliance">
              <div class="hint-banner" style="margin-bottom: 16px">
                GB 5296.4 强制项：制造者名称与地址、产品名称、号型规格、纤维含量、维护方法、执行标准、安全类别、质量等级。
                婴童袜（36 个月及以下）执行 GB 31701，安全类别必须为 A 类。
              </div>
              <el-form :model="spu" label-width="130px">
                <div class="grid grid-2">
                  <el-form-item label="制造者名称" required><el-input v-model="spu.manufacturer" /></el-form-item>
                  <el-form-item label="制造者地址" required><el-input v-model="spu.manufacturerAddr" /></el-form-item>
                  <el-form-item label="执行标准" required><el-input v-model="spu.execStandard" placeholder="FZ/T 73001-2016" /></el-form-item>
                  <el-form-item label="安全类别" required>
                    <el-select v-model="spu.safetyCategory" style="width: 100%">
                      <el-option label="A 类（婴幼儿）" value="A" />
                      <el-option label="B 类（直接接触皮肤）" value="B" />
                      <el-option label="C 类（非直接接触）" value="C" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="质量等级" required>
                    <el-select v-model="spu.qualityGrade" style="width: 100%">
                      <el-option label="优等品" value="优等品" />
                      <el-option label="一等品" value="一等品" />
                      <el-option label="合格品" value="合格品" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="婴童月龄">
                    <el-input-number v-model="spu.babyMonths" :min="0" :max="120" style="width: 100%" />
                    <div class="form-tip">≤36 个月时安全类别必须为 A 类</div>
                  </el-form-item>
                </div>
                <el-form-item label="维护方法" required>
                  <el-input v-model="spu.careMethod" placeholder="30℃以下手洗，不可漂白，阴凉平铺晾干" />
                </el-form-item>
                <el-form-item label="检测报告">
                  <el-switch v-model="spu.hasCertReport" active-text="有检测报告" inactive-text="无" />
                </el-form-item>
                <div v-if="spu.hasCertReport" class="grid grid-2">
                  <el-form-item label="报告编号"><el-input v-model="spu.certReportNo" /></el-form-item>
                  <el-form-item label="检测机构"><el-input v-model="spu.certOrg" /></el-form-item>
                </div>
              </el-form>

              <div class="section-title">纤维含量（合计必须 100%）</div>
              <el-table :data="fibers" size="small" border>
                <el-table-column label="纤维名称" min-width="160">
                  <template #default="{ row }"><el-input v-model="row.fiberName" size="small" /></template>
                </el-table-column>
                <el-table-column label="百分比 %" width="150">
                  <template #default="{ row }"><el-input-number v-model="row.percent" :min="0" :max="100" :precision="2" size="small" /></template>
                </el-table-column>
                <el-table-column width="80">
                  <template #default="{ $index }">
                    <el-button text type="danger" size="small" @click="fibers.splice($index, 1)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div class="fiber-foot">
                <el-button size="small" @click="fibers.push({ fiberName: '', percent: 0 })"><el-icon><Plus /></el-icon>添加成分</el-button>
                <span :class="fiberTotal === 100 ? 'ok' : 'bad'">合计：{{ fiberTotal }}%</span>
              </div>
            </el-tab-pane>

            <el-tab-pane label="商品图片" name="images">
              <div v-for="group in imageGroups" :key="group.type" class="img-group">
                <div class="img-head">
                  <strong>{{ group.label }}</strong>
                  <span class="muted">{{ group.tip }}</span>
                </div>
                <ImageUploader :model-value="imageUrls(group.type)" multiple :limit="9"
                               :biz-type="'product-' + group.type.toLowerCase()"
                               @update:model-value="(v) => setImages(group.type, v)" />
              </div>
              <div class="img-group">
                <div class="img-head"><strong>按颜色绑定主图</strong><span class="muted">一色一图，SKU 列表将自动带上对应图片</span></div>
                <div class="color-image-grid">
                  <div v-for="c in colors" :key="c.id" class="color-image-card">
                    <div class="color-line">
                      <span class="swatch" :style="{ background: c.rgb }" />
                      <span>{{ c.colorName }}</span>
                    </div>
                    <ImageUploader :model-value="colorImage(c.id)" :biz-type="'product-color'"
                                   @update:model-value="(v) => setColorImage(c.id, v as string)" />
                  </div>
                </div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="SKU 矩阵" name="skus">
              <div class="hint-banner" style="margin-bottom: 14px">
                选择颜色 × 尺码一键生成 SKU；编码与条码自动生成，重复生成不会产生重复 SKU。已有 6 色 × 4 码可一次生成 24 个。
              </div>
              <div class="matrix-box">
                <div class="matrix-label">颜色（多选）</div>
                <el-checkbox-group v-model="selectedColors">
                  <el-checkbox v-for="c in colors" :key="c.id" :value="c.id" border>
                    <span class="swatch tiny" :style="{ background: c.rgb }" /> {{ c.colorName }}
                  </el-checkbox>
                </el-checkbox-group>
                <div class="matrix-label">尺码（多选）</div>
                <el-checkbox-group v-model="selectedSizes">
                  <el-checkbox v-for="s in sizes" :key="s.id" :value="s.id" border>{{ s.sizeName }}</el-checkbox>
                </el-checkbox-group>
                <div class="matrix-label">默认价格</div>
                <div class="price-row">
                  <el-input-number v-model="matrixPrice.retailPrice" :min="0" :precision="2" placeholder="零售价" />
                  <span class="muted">零售</span>
                  <el-input-number v-model="matrixPrice.memberPrice" :min="0" :precision="2" placeholder="会员价" />
                  <span class="muted">会员</span>
                  <el-input-number v-model="matrixPrice.agentPrice" :min="0" :precision="2" placeholder="代发价" />
                  <span class="muted">代发</span>
                  <el-input-number v-model="matrixPrice.costPrice" :min="0" :precision="2" placeholder="成本" />
                  <span class="muted">成本</span>
                  <el-button type="primary" :loading="generating" @click="generate">生成矩阵</el-button>
                </div>
              </div>

              <div class="toolbar" style="margin-top: 16px">
                <span class="muted">已生成 {{ skus.length }} 个 SKU</span>
                <div class="grow" />
                <el-button @click="saveSkus">保存价格与状态</el-button>
              </div>
              <el-table :data="skus" size="small" border max-height="520">
                <el-table-column prop="skuCode" label="SKU 编码" width="170" />
                <el-table-column prop="barcode" label="条码" width="140" />
                <el-table-column prop="colorName" label="颜色" width="100" />
                <el-table-column prop="sizeName" label="尺码" width="110" />
                <el-table-column label="零售价" width="120">
                  <template #default="{ row }"><el-input-number v-model="row.retailPrice" :min="0" :precision="2" size="small" controls-position="right" /></template>
                </el-table-column>
                <el-table-column label="会员价" width="120">
                  <template #default="{ row }"><el-input-number v-model="row.memberPrice" :min="0" :precision="2" size="small" controls-position="right" /></template>
                </el-table-column>
                <el-table-column label="代发价" width="120">
                  <template #default="{ row }"><el-input-number v-model="row.agentPrice" :min="0" :precision="2" size="small" controls-position="right" /></template>
                </el-table-column>
                <el-table-column label="成本" width="110">
                  <template #default="{ row }"><el-input-number v-model="row.costPrice" :min="0" :precision="2" size="small" controls-position="right" /></template>
                </el-table-column>
                <el-table-column label="状态" width="100">
                  <template #default="{ row }">
                    <el-select v-model="row.status" size="small">
                      <el-option label="启用" value="active" />
                      <el-option label="停用" value="inactive" />
                    </el-select>
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="批发阶梯价" name="wholesale">
              <div class="hint-banner" style="margin-bottom: 14px">
                批发阶梯价按数量区间生效，起订量由系统参数控制（默认 100 双）；大货支持定金 + 尾款。
              </div>
              <el-table :data="wholesaleTiers" size="small" border>
                <el-table-column label="起订量（双）" width="170">
                  <template #default="{ row }"><el-input-number v-model="row.minQty" :min="1" size="small" /></template>
                </el-table-column>
                <el-table-column label="结束量（不含）" width="170">
                  <template #default="{ row }"><el-input-number v-model="row.maxQty" :min="1" size="small" placeholder="不限" /></template>
                </el-table-column>
                <el-table-column label="单价（元）" width="170">
                  <template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="2" size="small" /></template>
                </el-table-column>
                <el-table-column>
                  <template #default="{ $index }">
                    <el-button text type="danger" size="small" @click="wholesaleTiers.splice($index, 1)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div style="margin-top: 12px; display: flex; gap: 12px">
                <el-button size="small" @click="wholesaleTiers.push({ minQty: 100, maxQty: 499, price: 22 })">
                  <el-icon><Plus /></el-icon>添加档位
                </el-button>
                <el-button size="small" type="primary" @click="saveWholesale">保存阶梯价</el-button>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>

      <div class="side">
        <div class="card">
          <div class="card-title">
            <span>合规校验</span>
            <el-button text type="primary" size="small" :disabled="!spu.id" @click="refreshCompliance">重新校验</el-button>
          </div>
          <div class="compliance-score">
            <el-progress type="dashboard" :percentage="compliancePercent" :color="compliancePercent >= 100 ? '#12a150' : '#d97706'" />
            <div class="muted">{{ compliance?.canPublish ? '可上架' : '存在阻断项' }}</div>
          </div>
          <ul v-if="compliance?.issues?.length" class="issue-list">
            <li v-for="issue in compliance.issues" :key="issue">{{ issue }}</li>
          </ul>
          <div v-else-if="spu.id" class="ok-line"><el-icon><CircleCheck /></el-icon> 标识要素完整</div>
          <div v-else class="muted">保存后可执行完整校验</div>
        </div>
        <div class="card">
          <div class="card-title">商品状态</div>
          <el-descriptions :column="1" size="small" border>
            <el-descriptions-item label="款号">{{ spu.spuNo || '保存后生成' }}</el-descriptions-item>
            <el-descriptions-item label="状态"><StatusTag :value="spu.status" type="product" /></el-descriptions-item>
            <el-descriptions-item label="SKU 数">{{ skus.length }}</el-descriptions-item>
            <el-descriptions-item label="纤维合计">
              <span :class="fiberTotal === 100 ? 'ok' : 'bad'">{{ fiberTotal }}%</span>
            </el-descriptions-item>
          </el-descriptions>
        </div>
        <div class="card">
          <div class="card-title">上架前检查</div>
          <ul class="check-list">
            <li :class="{ done: spu.name && spu.spec }">产品名称与号型规格</li>
            <li :class="{ done: fibers.length && fiberTotal === 100 }">纤维含量合计 100%</li>
            <li :class="{ done: spu.execStandard }">执行标准</li>
            <li :class="{ done: spu.safetyCategory }">安全类别 A/B/C</li>
            <li :class="{ done: spu.qualityGrade }">质量等级</li>
            <li :class="{ done: spu.careMethod }">维护方法</li>
            <li :class="{ done: spu.manufacturer && spu.manufacturerAddr }">制造者名称与地址</li>
            <li :class="{ done: skus.length > 0 }">至少 1 个 SKU</li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import StatusTag from '../../../components/StatusTag.vue'
import ImageUploader from '../../../components/ImageUploader.vue'
import { productApi } from '../../../api'

const route = useRoute()
const router = useRouter()
const tab = ref('basic')
const saving = ref(false)
const generating = ref(false)
const categories = ref<any[]>([])
const colors = ref<any[]>([])
const sizes = ref<any[]>([])
const skus = ref<any[]>([])
const fibers = ref<{ fiberName: string; percent: number }[]>([])
const images = ref<{ imageType: string; colorId?: number; url: string }[]>([])
const wholesaleTiers = ref<any[]>([])
const selectedColors = ref<number[]>([])
const selectedSizes = ref<number[]>([])
const matrixPrice = reactive({ retailPrice: 39, memberPrice: 35, agentPrice: 25, costPrice: 12 })
const compliance = ref<any>(null)

const spu = reactive<any>({
  id: null, spuNo: '', name: '', nameEn: '', categoryId: null, needleCount: '200', craft: '',
  material: '', thickness: '常规', season: '', scene: '', origin: '浙江诸暨', brand: '孔雀鸟',
  spec: '', description: '', descriptionEn: '', safetyCategory: 'B', execStandard: 'FZ/T 73001-2016',
  qualityGrade: '一等品', careMethod: '30℃以下手洗，不可漂白，阴凉平铺晾干',
  hasCertReport: false, certReportNo: '', certOrg: '', babyMonths: null, sort: 0, status: 'DRAFT'
})

const imageGroups = [
  { type: 'MAIN', label: '主图', tip: '建议 1:1，白底或场景首图' },
  { type: 'MODEL', label: '模特图', tip: '展示上脚效果' },
  { type: 'DETAIL', label: '细节图', tip: '袜口 / 跟部 / 缝头' },
  { type: 'SCENE', label: '场景图', tip: '居家、通勤、运动场景' }
]

const fiberTotal = computed(() => Math.round(fibers.value.reduce((sum, f) => sum + Number(f.percent || 0), 0) * 100) / 100)
const compliancePercent = computed(() => {
  if (compliance.value?.canPublish) return 100
  return Math.max(10, 100 - (compliance.value?.issues?.length || 4) * 18)
})

function imageUrls(type: string) {
  return images.value.filter((i) => i.imageType === type).map((i) => i.url)
}

function setImages(type: string, urls: string[]) {
  images.value = images.value.filter((i) => i.imageType !== type)
    .concat(urls.map((url) => ({ imageType: type, url })))
}

function colorImage(colorId: number) {
  return images.value.find((i) => i.imageType === 'COLOR' && i.colorId === colorId)?.url || ''
}

function setColorImage(colorId: number, url: string) {
  images.value = images.value.filter((i) => !(i.imageType === 'COLOR' && i.colorId === colorId))
  if (url) images.value.push({ imageType: 'COLOR', colorId, url })
}

async function loadDetail(id: number) {
  const detail: any = await productApi.detail(id)
  Object.assign(spu, {
    id: detail.id, spuNo: detail.spuNo, name: detail.name, nameEn: detail.nameEn,
    categoryId: detail.categoryId, needleCount: detail.needleCount, craft: detail.craft,
    material: detail.material, thickness: detail.thickness, season: detail.season,
    scene: detail.scene, origin: detail.origin, brand: detail.brand, spec: detail.spec,
    description: detail.description, descriptionEn: detail.descriptionEn,
    safetyCategory: detail.safetyCategory, execStandard: detail.execStandard,
    qualityGrade: detail.qualityGrade, careMethod: detail.careMethod,
    hasCertReport: detail.hasCertReport === 1, certReportNo: detail.certReportNo,
    certOrg: detail.certOrg, babyMonths: detail.babyMonths, sort: detail.sort, status: detail.status
  })
  fibers.value = (detail.fibers || []).map((f: any) => ({ fiberName: f.fiberName, percent: Number(f.percent) }))
  images.value = (detail.images || []).map((i: any) => ({ imageType: i.imageType, colorId: i.colorId, url: i.url }))
  wholesaleTiers.value = (detail.wholesalePrices || []).map((t: any) => ({
    minQty: t.minQty, maxQty: t.maxQty, price: Number(t.price)
  }))
  skus.value = detail.skus || []
  compliance.value = detail.compliance
  selectedColors.value = [...new Set(skus.value.map((s: any) => s.colorId).filter(Boolean))] as number[]
  selectedSizes.value = [...new Set(skus.value.map((s: any) => s.sizeId).filter(Boolean))] as number[]
}

function payload(publish = false) {
  return {
    ...spu,
    fibers: fibers.value,
    images: images.value,
    wholesalePrices: wholesaleTiers.value,
    publish
  }
}

async function save(publish = false, silent = false) {
  if (!spu.name) {
    ElMessage.warning('请填写商品名称')
    throw new Error('name required')
  }
  saving.value = true
  try {
    const detail: any = await productApi.save(payload(publish))
    const wasNew = !spu.id
    spu.id = detail.id
    spu.spuNo = detail.spuNo
    spu.status = detail.status
    if (wasNew) {
      await router.replace(`/tenant/product/edit/${detail.id}`)
    }
    await loadDetail(detail.id)
    if (!silent) ElMessage.success(publish ? '已保存并上架' : '已保存')
    return detail
  } finally {
    saving.value = false
  }
}

async function saveAndPublish() {
  try {
    const detail = await save(false, true)
    await productApi.publish(detail.id)
    ElMessage.success('标识校验通过，已上架')
    await loadDetail(detail.id)
  } catch (e: any) {
    if (e?.message !== 'name required') {
      // 后端会返回具体阻断项，http 拦截器已提示
    }
  }
}

async function refreshCompliance() {
  if (!spu.id) return
  compliance.value = await productApi.compliance(spu.id)
}

async function generate() {
  if (!spu.id) {
    ElMessage.warning('请先保存商品基础信息')
    return
  }
  if (!selectedColors.value.length || !selectedSizes.value.length) {
    ElMessage.warning('请选择颜色与尺码')
    return
  }
  generating.value = true
  try {
    const result: any = await productApi.matrix(spu.id, {
      colorIds: selectedColors.value, sizeIds: selectedSizes.value, ...matrixPrice
    })
    ElMessage.success(`已生成 ${result.created} 个 SKU`)
    await loadDetail(spu.id)
  } finally {
    generating.value = false
  }
}

async function saveSkus() {
  if (!spu.id) return
  await productApi.updateSkus(spu.id, {
    skus: skus.value.map((s) => ({
      id: s.id, retailPrice: s.retailPrice, memberPrice: s.memberPrice, agentPrice: s.agentPrice,
      costPrice: s.costPrice, minPrice: s.minPrice, status: s.status, imageUrl: s.imageUrl
    }))
  })
  ElMessage.success('SKU 价格已保存')
}

async function saveWholesale() {
  if (!spu.id) {
    ElMessage.warning('请先保存商品')
    return
  }
  await productApi.wholesale(spu.id, { tiers: wholesaleTiers.value })
  ElMessage.success('批发阶梯价已保存')
}

onMounted(async () => {
  categories.value = await productApi.categories() as any[]
  colors.value = await productApi.colors() as any[]
  sizes.value = await productApi.sizes() as any[]
  if (!fibers.value.length) {
    fibers.value = [
      { fiberName: '精梳棉', percent: 78 },
      { fiberName: '锦纶', percent: 18 },
      { fiberName: '氨纶', percent: 4 }
    ]
  }
  const id = route.params.id ? Number(route.params.id) : null
  if (id) {
    await loadDetail(id)
  } else {
    selectedColors.value = (colors.value || []).map((c: any) => c.id)
    selectedSizes.value = (sizes.value || []).slice(0, 4).map((s: any) => s.id)
  }
})
</script>

<style scoped>
.side { position: sticky; top: 118px; display: flex; flex-direction: column; gap: 16px; }
.side .card { margin-top: 0; }
.compliance-score { display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 6px 0 12px; }
.issue-list { color: var(--danger); font-size: 12px; line-height: 1.9; padding-left: 16px; margin: 0; }
.ok-line { color: var(--success); display: flex; align-items: center; gap: 6px; font-size: 13px; }
.ok { color: var(--success); font-weight: 600; }
.bad { color: var(--danger); font-weight: 600; }
.fiber-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 10px; }
.img-group { margin-bottom: 24px; }
.img-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 10px; }
.img-head .muted { font-size: 12px; }
.color-image-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.color-image-card { border: 1px solid var(--line); border-radius: 6px; padding: 10px; }
.color-line { display: flex; align-items: center; gap: 8px; font-size: 13px; margin-bottom: 8px; }
.swatch { width: 18px; height: 18px; border-radius: 4px; border: 1px solid rgba(0,0,0,.08); display: inline-block; }
.swatch.tiny { width: 12px; height: 12px; margin-right: 4px; vertical-align: -1px; }
.matrix-box { border: 1px solid var(--line); border-radius: 8px; padding: 14px 16px; background: #fbfcff; }
.matrix-label { font-size: 12px; color: var(--muted); margin: 10px 0 8px; }
.matrix-label:first-child { margin-top: 0; }
.price-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.check-list { margin: 0; padding-left: 18px; color: var(--muted); font-size: 12px; line-height: 2; }
.check-list li.done { color: var(--success); }
</style>


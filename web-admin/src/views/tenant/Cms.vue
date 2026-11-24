<template>
  <div class="page">
    <PageHeader title="工厂实力与内容" sub="工厂档案、车间素材、轮播与官网/小程序同步">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="工厂档案" name="factory">
          <el-form :model="factory" label-width="120px" style="max-width: 900px">
            <div class="grid grid-2">
              <el-form-item label="工厂名称"><el-input v-model="factory.name" /></el-form-item>
              <el-form-item label="厂房面积㎡"><el-input-number v-model="factory.areaSqm" :min="0" /></el-form-item>
              <el-form-item label="袜机数量"><el-input-number v-model="factory.machineCount" :min="0" /></el-form-item>
              <el-form-item label="针数类型"><el-input v-model="factory.needleTypes" /></el-form-item>
              <el-form-item label="月产能"><el-input v-model="factory.monthlyCapacity" /></el-form-item>
              <el-form-item label="后整能力"><el-input v-model="factory.finishing" /></el-form-item>
            </div>
            <el-form-item label="质检流程"><el-input v-model="factory.qcProcess" type="textarea" :rows="3" /></el-form-item>
            <el-form-item label="认证"><el-input v-model="factory.certifications" type="textarea" :rows="2" /></el-form-item>
            <el-form-item label="合作案例"><el-input v-model="factory.cases" type="textarea" :rows="2" /></el-form-item>
            <el-form-item label="车间视频">
              <el-input v-model="factory.videoUrl" placeholder="视频 URL" />
            </el-form-item>
            <el-form-item label="中文介绍"><el-input v-model="factory.intro" type="textarea" :rows="3" /></el-form-item>
            <el-form-item label="English"><el-input v-model="factory.introEn" type="textarea" :rows="3" /></el-form-item>
            <el-button type="primary" @click="saveFactory">保存工厂档案</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="素材库" name="assets">
          <div class="toolbar">
            <el-button type="primary" @click="openAsset()">新增素材</el-button>
            <span class="muted">素材可绑定官网「工厂实力」页与小程序「工厂」页</span>
          </div>
          <div class="asset-grid">
            <div v-for="a in assets" :key="a.id" class="asset-card">
              <el-image :src="a.url" fit="cover" class="asset-img" :preview-src-list="[a.url]" preview-teleported />
              <div class="asset-body">
                <div class="asset-type">{{ a.assetType }} · {{ a.target }}</div>
                <div class="asset-title">{{ a.title }}</div>
                <el-button text type="danger" size="small" @click="removeAsset(a)">删除</el-button>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="轮播" name="banners">
          <div class="toolbar">
            <el-button type="primary" @click="openBanner()">新增轮播</el-button>
          </div>
          <div class="asset-grid">
            <div v-for="b in banners" :key="b.id" class="asset-card">
              <el-image :src="b.imageUrl" fit="cover" class="asset-img" />
              <div class="asset-body">
                <div class="asset-type">{{ b.endType }}</div>
                <div class="asset-title">{{ b.name }}</div>
                <el-button text type="danger" size="small" @click="removeBanner(b)">删除</el-button>
              </div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="assetDialog.visible" title="新增素材" width="520px">
      <el-form :model="assetDialog.form" label-width="90px">
        <el-form-item label="类型">
          <el-select v-model="assetDialog.form.assetType" style="width: 100%">
            <el-option label="车间" value="WORKSHOP" />
            <el-option label="设备" value="EQUIPMENT" />
            <el-option label="质检" value="QC" />
            <el-option label="样品间" value="SHOWROOM" />
            <el-option label="视频" value="VIDEO" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="assetDialog.form.title" /></el-form-item>
        <el-form-item label="图片">
          <ImageUploader v-model="assetDialog.form.url" biz-type="factory" />
        </el-form-item>
        <el-form-item label="展示端">
          <el-select v-model="assetDialog.form.target" style="width: 100%">
            <el-option label="官网" value="PORTAL" />
            <el-option label="小程序" value="MINI" />
            <el-option label="两端" value="BOTH" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="assetDialog.form.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assetDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveAsset">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bannerDialog.visible" title="新增轮播" width="520px">
      <el-form :model="bannerDialog.form" label-width="90px">
        <el-form-item label="名称"><el-input v-model="bannerDialog.form.name" /></el-form-item>
        <el-form-item label="图片">
          <ImageUploader v-model="bannerDialog.form.imageUrl" biz-type="banner" />
        </el-form-item>
        <el-form-item label="链接"><el-input v-model="bannerDialog.form.linkUrl" /></el-form-item>
        <el-form-item label="展示端">
          <el-select v-model="bannerDialog.form.endType" style="width: 100%">
            <el-option label="官网" value="PORTAL" />
            <el-option label="小程序" value="MINI" />
            <el-option label="H5" value="H5" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="bannerDialog.form.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bannerDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveBanner">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import ImageUploader from '../../components/ImageUploader.vue'
import { cmsApi } from '../../api'

const tab = ref('factory')
const factory = ref<any>({})
const assets = ref<any[]>([])
const banners = ref<any[]>([])
const assetDialog = reactive({ visible: false, form: {} as any })
const bannerDialog = reactive({ visible: false, form: {} as any })

async function loadAll() {
  factory.value = await cmsApi.factory() as any
  assets.value = await cmsApi.assets() as any[]
  banners.value = await cmsApi.banners() as any[]
}

async function saveFactory() {
  await cmsApi.saveFactory(factory.value)
  ElMessage.success('工厂档案已保存，官网与小程序同步生效')
}

function openAsset() {
  assetDialog.form = { assetType: 'WORKSHOP', title: '', url: '', target: 'BOTH', sort: 0, status: 'active' }
  assetDialog.visible = true
}

async function saveAsset() {
  await cmsApi.saveAsset(assetDialog.form)
  ElMessage.success('已保存')
  assetDialog.visible = false
  assets.value = await cmsApi.assets() as any[]
}

async function removeAsset(row: any) {
  await cmsApi.deleteAsset(row.id)
  assets.value = await cmsApi.assets() as any[]
}

function openBanner() {
  bannerDialog.form = { name: '', imageUrl: '', linkUrl: '', endType: 'PORTAL', sort: 0, status: 'active' }
  bannerDialog.visible = true
}

async function saveBanner() {
  await cmsApi.saveBanner(bannerDialog.form)
  ElMessage.success('已保存')
  bannerDialog.visible = false
  banners.value = await cmsApi.banners() as any[]
}

async function removeBanner(row: any) {
  await cmsApi.deleteBanner(row.id)
  banners.value = await cmsApi.banners() as any[]
}

onMounted(loadAll)
</script>

<style scoped>
.asset-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.asset-card { border: 1px solid var(--line); border-radius: 6px; overflow: hidden; }
.asset-img { width: 100%; height: 130px; }
.asset-body { padding: 10px; display: flex; flex-direction: column; gap: 4px; }
.asset-type { font-size: 11px; color: var(--brand); }
.asset-title { font-size: 13px; font-weight: 600; }
@media (max-width: 1100px) { .asset-grid { grid-template-columns: repeat(2, 1fr); } }
</style>

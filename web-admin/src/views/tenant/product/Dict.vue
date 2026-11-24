﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="商品字典" sub="分类、颜色（色号 + 色卡）、尺码（婴童 cm / 儿童 cm / 成人鞋码）" />
    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="分类" name="category">
          <div class="toolbar">
            <el-button type="primary" @click="openCategory()"><el-icon><Plus /></el-icon>新增分类</el-button>
          </div>
          <el-table :data="categories" row-key="id" :tree-props="{ children: 'children' }" default-expand-all stripe border>
            <el-table-column prop="name" label="分类名称" min-width="180" />
            <el-table-column prop="nameEn" label="英文名" min-width="180" />
            <el-table-column prop="sort" label="排序" width="80" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><StatusTag :value="row.status" /></template>
            </el-table-column>
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openCategory(row)">编辑</el-button>
                <el-button text type="danger" size="small" @click="removeCategory(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="颜色库" name="color">
          <div class="toolbar">
            <el-button type="primary" @click="openColor()"><el-icon><Plus /></el-icon>新增颜色</el-button>
          </div>
          <el-table :data="colors" stripe border>
            <el-table-column label="色卡" width="90">
              <template #default="{ row }">
                <div class="swatch" :style="{ background: row.rgb || '#eee' }" />
              </template>
            </el-table-column>
            <el-table-column prop="colorCode" label="色号" width="110" />
            <el-table-column prop="colorName" label="颜色名称" width="140" />
            <el-table-column prop="colorNameEn" label="英文名" width="140" />
            <el-table-column prop="rgb" label="RGB" width="120" />
            <el-table-column label="色卡图" min-width="120">
              <template #default="{ row }">
                <el-image v-if="row.imageUrl" :src="row.imageUrl" fit="cover" style="width: 48px; height: 48px; border-radius: 4px" />
                <span v-else class="muted">未上传</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openColor(row)">编辑</el-button>
                <el-button text type="danger" size="small" @click="removeColor(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="尺码库" name="size">
          <div class="toolbar">
            <el-button type="primary" @click="openSize()"><el-icon><Plus /></el-icon>新增尺码</el-button>
          </div>
          <el-table :data="sizes" stripe border>
            <el-table-column prop="sizeCode" label="尺码编码" width="110" />
            <el-table-column prop="sizeName" label="尺码名称" width="150" />
            <el-table-column label="类型" width="100">
              <template #default="{ row }">{{ typeLabel(row.sizeType) }}</template>
            </el-table-column>
            <el-table-column label="脚长区间 cm" width="140">
              <template #default="{ row }">{{ row.footMin || '-' }} - {{ row.footMax || '-' }}</template>
            </el-table-column>
            <el-table-column label="适穿鞋码" width="120">
              <template #default="{ row }">{{ row.shoeMin ? `${row.shoeMin}-${row.shoeMax}` : '-' }}</template>
            </el-table-column>
            <el-table-column label="月龄" width="110">
              <template #default="{ row }">{{ row.ageMinMonth != null ? `${row.ageMinMonth}-${row.ageMaxMonth} 月` : '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openSize(row)">编辑</el-button>
                <el-button text type="danger" size="small" @click="removeSize(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="hint-banner" style="margin-top: 14px">
            婴童袜（36 个月及以下）安全类别必须为 A 类并执行 GB 31701；尺码助手会按脚长 / 鞋码 / 月龄推荐。
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="categoryDialog.visible" :title="categoryDialog.form.id ? '编辑分类' : '新增分类'" width="480px">
      <el-form :model="categoryDialog.form" label-width="90px">
        <el-form-item label="上级分类">
          <el-tree-select v-model="categoryDialog.form.parentId" :data="categoryTreeOptions"
                          :props="{ label: 'name', value: 'id', children: 'children' }" check-strictly clearable style="width: 100%" />
        </el-form-item>
        <el-form-item label="分类名称"><el-input v-model="categoryDialog.form.name" /></el-form-item>
        <el-form-item label="英文名"><el-input v-model="categoryDialog.form.nameEn" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="categoryDialog.form.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="colorDialog.visible" :title="colorDialog.form.id ? '编辑颜色' : '新增颜色'" width="560px">
      <el-form :model="colorDialog.form" label-width="90px">
        <el-form-item label="色号"><el-input v-model="colorDialog.form.colorCode" placeholder="C01" /></el-form-item>
        <el-form-item label="颜色名称"><el-input v-model="colorDialog.form.colorName" /></el-form-item>
        <el-form-item label="英文名"><el-input v-model="colorDialog.form.colorNameEn" /></el-form-item>
        <el-form-item label="RGB"><el-input v-model="colorDialog.form.rgb" placeholder="#EFE9DD" /></el-form-item>
        <el-form-item label="色卡图">
          <ImageUploader v-model="colorDialog.form.imageUrl" biz-type="color" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="colorDialog.form.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="colorDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveColor">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="sizeDialog.visible" :title="sizeDialog.form.id ? '编辑尺码' : '新增尺码'" width="600px">
      <el-form :model="sizeDialog.form" label-width="110px">
        <el-form-item label="尺码编码"><el-input v-model="sizeDialog.form.sizeCode" /></el-form-item>
        <el-form-item label="尺码名称"><el-input v-model="sizeDialog.form.sizeName" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="sizeDialog.form.sizeType">
            <el-radio-button value="ADULT">成人</el-radio-button>
            <el-radio-button value="CHILD">儿童</el-radio-button>
            <el-radio-button value="BABY">婴童</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <div class="grid grid-2">
          <el-form-item label="脚长最小 cm"><el-input-number v-model="sizeDialog.form.footMin" :min="0" :precision="1" /></el-form-item>
          <el-form-item label="脚长最大 cm"><el-input-number v-model="sizeDialog.form.footMax" :min="0" :precision="1" /></el-form-item>
          <el-form-item label="鞋码最小"><el-input-number v-model="sizeDialog.form.shoeMin" :min="0" /></el-form-item>
          <el-form-item label="鞋码最大"><el-input-number v-model="sizeDialog.form.shoeMax" :min="0" /></el-form-item>
          <el-form-item label="月龄最小"><el-input-number v-model="sizeDialog.form.ageMinMonth" :min="0" /></el-form-item>
          <el-form-item label="月龄最大"><el-input-number v-model="sizeDialog.form.ageMaxMonth" :min="0" /></el-form-item>
        </div>
        <el-form-item label="排序"><el-input-number v-model="sizeDialog.form.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sizeDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveSize">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import StatusTag from '../../../components/StatusTag.vue'
import ImageUploader from '../../../components/ImageUploader.vue'
import { productApi } from '../../../api'

const tab = ref('category')
const categories = ref<any[]>([])
const colors = ref<any[]>([])
const sizes = ref<any[]>([])
const categoryDialog = reactive({ visible: false, form: {} as any })
const colorDialog = reactive({ visible: false, form: {} as any })
const sizeDialog = reactive({ visible: false, form: {} as any })

const categoryTreeOptions = computed(() => [{ id: 0, name: '顶级分类', children: categories.value }])

function typeLabel(t: string) {
  return { ADULT: '成人', CHILD: '儿童', BABY: '婴童' }[t] || t
}

async function load() {
  categories.value = await productApi.categories() as any[]
  colors.value = await productApi.colors() as any[]
  sizes.value = await productApi.sizes() as any[]
}

function openCategory(row?: any) {
  categoryDialog.form = row
    ? { ...row }
    : { parentId: 0, name: '', nameEn: '', sort: 0, status: 'active' }
  categoryDialog.visible = true
}

async function saveCategory() {
  await productApi.saveCategory(categoryDialog.form)
  ElMessage.success('已保存')
  categoryDialog.visible = false
  load()
}

async function removeCategory(row: any) {
  await ElMessageBox.confirm(`确认删除分类「${row.name}」？`, '删除确认', { type: 'warning' })
  await productApi.deleteCategory(row.id)
  ElMessage.success('已删除')
  load()
}

function openColor(row?: any) {
  colorDialog.form = row ? { ...row } : { colorCode: '', colorName: '', colorNameEn: '', rgb: '#CCCCCC', imageUrl: '', sort: 0, status: 'active' }
  colorDialog.visible = true
}

async function saveColor() {
  await productApi.saveColor(colorDialog.form)
  ElMessage.success('已保存')
  colorDialog.visible = false
  load()
}

async function removeColor(row: any) {
  await ElMessageBox.confirm(`确认删除颜色「${row.colorName}」？已被 SKU 使用的颜色不能删除。`, '删除确认', { type: 'warning' })
  await productApi.deleteColor(row.id)
  ElMessage.success('已删除')
  load()
}

function openSize(row?: any) {
  sizeDialog.form = row ? { ...row } : {
    sizeCode: '', sizeName: '', sizeType: 'ADULT', footMin: null, footMax: null,
    shoeMin: null, shoeMax: null, ageMinMonth: null, ageMaxMonth: null, sort: 0, status: 'active'
  }
  sizeDialog.visible = true
}

async function saveSize() {
  await productApi.saveSize(sizeDialog.form)
  ElMessage.success('已保存')
  sizeDialog.visible = false
  load()
}

async function removeSize(row: any) {
  await ElMessageBox.confirm(`确认删除尺码「${row.sizeName}」？`, '删除确认', { type: 'warning' })
  await productApi.deleteSize(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.swatch { width: 42px; height: 42px; border-radius: 6px; border: 1px solid var(--line); }
</style>


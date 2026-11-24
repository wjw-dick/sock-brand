﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="菜单可视化" sub="公众号 / PC 官网 / PC 后台 / 小程序 tabBar / H5 底部导航；整树保存后实时生效">
      <template #actions>
        <el-button type="primary" :loading="saving" @click="saveTree">整树保存并生效</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-radio-group v-model="endType" @change="load">
          <el-radio-button value="PC_ADMIN">PC 后台</el-radio-button>
          <el-radio-button value="PORTAL">PC 官网</el-radio-button>
          <el-radio-button value="MINI">小程序 tabBar</el-radio-button>
          <el-radio-button value="H5">H5 底部导航</el-radio-button>
          <el-radio-button value="WECHAT">公众号菜单</el-radio-button>
        </el-radio-group>
        <div class="grow" />
        <el-button @click="addRoot">新增顶级菜单</el-button>
      </div>

      <div class="menu-layout">
        <div class="menu-tree">
          <el-table :data="tree" row-key="id" :tree-props="{ children: 'children' }" default-expand-all border size="small">
            <el-table-column label="菜单名称" min-width="220">
              <template #default="{ row }">
                <el-icon style="vertical-align: -2px; margin-right: 6px"><component :is="row.icon || 'Menu'" /></el-icon>
                {{ row.menuName }}
              </template>
            </el-table-column>
            <el-table-column prop="path" label="路径 / 链接" min-width="180" />
            <el-table-column prop="sort" label="排序" width="70" />
            <el-table-column label="可见" width="70">
              <template #default="{ row }">{{ row.visible === 1 ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="200">
              <template #default="{ row }">
                <el-button v-if="endType === 'PC_ADMIN' || endType === 'PORTAL'" text type="primary" size="small" @click="addChild(row)">子菜单</el-button>
                <el-button text type="primary" size="small" @click="editMenu(row)">编辑</el-button>
                <el-button text type="danger" size="small" @click="removeNode(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="menu-preview">
          <div class="preview-title">实时预览</div>
          <div class="preview-body" :class="endType.toLowerCase()">
            <template v-if="endType === 'WECHAT'">
              <div class="wx-menu">
                <div v-for="m in tree" :key="m.id" class="wx-item">{{ m.menuName }}</div>
              </div>
            </template>
            <template v-else-if="endType === 'MINI' || endType === 'H5'">
              <div class="tabbar">
                <div v-for="m in tree" :key="m.id" class="tabitem">
                  <el-icon><component :is="m.icon || 'Menu'" /></el-icon>
                  <span>{{ m.menuName }}</span>
                </div>
              </div>
            </template>
            <template v-else>
              <div class="side-preview">
                <div v-for="m in tree" :key="m.id" class="side-item">
                  <div class="side-top">{{ m.menuName }}</div>
                  <div v-for="c in m.children" :key="c.id" class="side-child">{{ c.menuName }}</div>
                </div>
              </div>
            </template>
          </div>
          <div class="form-tip" v-if="endType === 'WECHAT'">
            公众号菜单层级：一级 ≤3、二级 ≤5；编辑归本页，发布请到「公众号 → 菜单管理」执行发布闸门。
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form :model="dialog.form" label-width="90px">
        <el-form-item label="名称"><el-input v-model="dialog.form.menuName" /></el-form-item>
        <el-form-item label="英文名"><el-input v-model="dialog.form.menuNameEn" /></el-form-item>
        <el-form-item label="路径/链接"><el-input v-model="dialog.form.path" /></el-form-item>
        <el-form-item label="图标">
          <el-select v-model="dialog.form.icon" filterable allow-create style="width: 100%">
            <el-option v-for="i in icons" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="dialog.form.sort" :min="0" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="dialog.form.menuType">
            <el-radio-button value="DIR">目录</el-radio-button>
            <el-radio-button value="MENU">菜单</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="可见">
          <el-switch v-model="dialog.form.visible" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveNode">保存节点</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import { systemApi } from '../../../api'

const endType = ref('PC_ADMIN')
const tree = ref<any[]>([])
const saving = ref(false)
const dialog = reactive({ visible: false, form: {} as any })
const icons = ['DataBoard', 'Goods', 'List', 'Collection', 'ShoppingCart', 'Tickets', 'Van', 'Box', 'Grid', 'PriceTag',
  'Share', 'User', 'Present', 'Document', 'Factory', 'ChatDotRound', 'Histogram', 'Setting', 'Menu']

async function load() {
  tree.value = await systemApi.menuTree(endType.value) as any[]
}

function addRoot() {
  dialog.form = { endType: endType.value, parentId: 0, menuName: '', menuNameEn: '', path: '', icon: 'Menu', sort: 0, visible: 1, menuType: 'MENU' }
  dialog.visible = true
}

function addChild(row: any) {
  dialog.form = { endType: endType.value, parentId: row.id, menuName: '', menuNameEn: '', path: '', icon: 'Menu', sort: 0, visible: 1, menuType: 'MENU' }
  dialog.visible = true
}

function editMenu(row: any) {
  dialog.form = { ...row, parentId: row.parentId || 0 }
  dialog.visible = true
}

async function saveNode() {
  await systemApi.saveMenu(dialog.form)
  ElMessage.success('节点已保存')
  dialog.visible = false
  load()
}

async function removeNode(row: any) {
  await ElMessageBox.confirm(`确认删除菜单「${row.menuName}」及其子菜单？`, '删除确认', { type: 'warning' })
  await systemApi.deleteMenu(row.id)
  ElMessage.success('已删除')
  load()
}

function strip(nodes: any[]): any[] {
  return nodes.map((n) => ({
    menuName: n.menuName, menuNameEn: n.menuNameEn, path: n.path, icon: n.icon,
    sort: n.sort, visible: n.visible, menuType: n.menuType, permCode: n.permCode,
    children: n.children?.length ? strip(n.children) : []
  }))
}

async function saveTree() {
  saving.value = true
  try {
    await systemApi.saveMenuTree({ endType: endType.value, items: strip(tree.value) })
    ElMessage.success('整树已保存，刷新前台即生效')
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.menu-layout { display: grid; grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr); gap: 18px; }
.menu-tree { min-width: 0; }
.menu-preview { border: 1px solid var(--line); border-radius: 8px; padding: 14px; background: #fafcff; }
.preview-title { font-size: 12px; color: var(--muted); margin-bottom: 10px; }
.preview-body { background: #fff; border: 1px solid var(--line); border-radius: 6px; min-height: 300px; padding: 12px; }
.side-preview { display: flex; flex-direction: column; gap: 6px; }
.side-item { border-bottom: 1px dashed var(--line); padding-bottom: 6px; }
.side-top { font-size: 13px; font-weight: 600; padding: 4px 8px; background: #f2f6fd; border-radius: 4px; }
.side-child { font-size: 12px; color: var(--ink-2); padding: 5px 18px; }
.tabbar { display: flex; justify-content: space-around; border-top: 1px solid var(--line); padding-top: 12px; }
.tabitem { display: flex; flex-direction: column; align-items: center; gap: 4px; font-size: 11px; color: var(--ink-2); }
.wx-menu { position: absolute; bottom: 0; left: 0; right: 0; }
.wx-item { display: inline-block; width: 33%; text-align: center; font-size: 12px; padding: 10px 0; border-top: 1px solid var(--line); }
.preview-body { position: relative; }
@media (max-width: 1100px) { .menu-layout { grid-template-columns: 1fr; } }
</style>


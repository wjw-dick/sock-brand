﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="用户与角色" sub="10+ 类业务角色、数据权限、仓库归属；席位超限会被套餐拦截">
      <template #actions>
        <el-button @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="用户" name="users">
          <div class="toolbar">
            <el-input v-model="userQuery.keyword" placeholder="账号 / 姓名" clearable style="width: 200px" />
            <el-button type="primary" @click="loadUsers">查询</el-button>
            <div class="grow" />
            <el-button type="primary" @click="openUser()">新增用户</el-button>
          </div>
          <el-table :data="users" stripe border>
            <el-table-column prop="username" label="账号" width="130" />
            <el-table-column prop="nickname" label="姓名" width="120" />
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column label="角色" min-width="220">
              <template #default="{ row }">
                <el-tag v-for="r in row.roleNames" :key="r" size="small" style="margin-right: 4px">{{ r }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="warehouseId" label="仓库 ID" width="90" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><StatusTag :value="row.status" /></template>
            </el-table-column>
            <el-table-column label="最后登录" width="170">
              <template #default="{ row }">{{ dt(row.lastLoginAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="260" fixed="right">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openUser(row)">编辑</el-button>
                <el-button text type="warning" size="small" @click="resetPassword(row)">重置密码</el-button>
                <el-button text size="small" @click="toggle(row)">{{ row.status === 'active' ? '停用' : '启用' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="userQuery.page" v-model:page-size="userQuery.size" :total="total"
                           layout="total, prev, pager, next" @change="loadUsers" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="角色" name="roles">
          <div class="toolbar">
            <el-button type="primary" @click="openRole()">新增角色</el-button>
          </div>
          <el-table :data="roles" stripe border>
            <el-table-column prop="roleCode" label="角色编码" width="160" />
            <el-table-column prop="roleName" label="角色名称" width="150" />
            <el-table-column prop="description" label="说明" min-width="240" />
            <el-table-column prop="dataScope" label="数据权限" width="110" />
            <el-table-column prop="userCount" label="用户数" width="90" />
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="openRole(row)">编辑</el-button>
                <el-button text type="danger" size="small" @click="removeRole(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="userDialog.visible" :title="userDialog.form.id ? '编辑用户' : '新增用户'" width="560px">
      <el-form :model="userDialog.form" label-width="100px">
        <el-form-item label="账号"><el-input v-model="userDialog.form.username" :disabled="!!userDialog.form.id" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="userDialog.form.nickname" /></el-form-item>
        <el-form-item v-if="!userDialog.form.id" label="初始密码"><el-input v-model="userDialog.form.password" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="userDialog.form.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="userDialog.form.email" /></el-form-item>
        <el-form-item label="角色">
          <el-checkbox-group v-model="userDialog.form.roleCodes">
            <el-checkbox v-for="r in roles" :key="r.roleCode" :value="r.roleCode">{{ r.roleName }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="仓库归属">
          <el-select v-model="userDialog.form.warehouseId" clearable style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveUser">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleDialog.visible" title="角色" width="480px">
      <el-form :model="roleDialog.form" label-width="100px">
        <el-form-item label="角色编码"><el-input v-model="roleDialog.form.roleCode" :disabled="!!roleDialog.form.id" /></el-form-item>
        <el-form-item label="角色名称"><el-input v-model="roleDialog.form.roleName" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="roleDialog.form.description" /></el-form-item>
        <el-form-item label="数据权限">
          <el-select v-model="roleDialog.form.dataScope" style="width: 100%">
            <el-option label="全部数据" value="ALL" />
            <el-option label="本仓库" value="WAREHOUSE" />
            <el-option label="仅本人" value="OWN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="saveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import StatusTag from '../../../components/StatusTag.vue'
import { inventoryApi, systemApi } from '../../../api'
import { dt } from '../../../utils/format'

const tab = ref('users')
const users = ref<any[]>([])
const roles = ref<any[]>([])
const warehouses = ref<any[]>([])
const total = ref(0)
const userQuery = reactive({ page: 1, size: 20, keyword: '' })
const userDialog = reactive({ visible: false, form: {} as any })
const roleDialog = reactive({ visible: false, form: {} as any })

async function loadAll() {
  roles.value = await systemApi.roles() as any[]
  warehouses.value = await inventoryApi.warehouses() as any[]
  await loadUsers()
}

async function loadUsers() {
  const data: any = await systemApi.users({ page: userQuery.page, size: userQuery.size, keyword: userQuery.keyword || undefined })
  users.value = data.list
  total.value = data.total
}

function openUser(row?: any) {
  userDialog.form = row ? {
    ...row, roleCodes: row.roles || []
  } : { username: '', nickname: '', password: '123456', phone: '', email: '', roleCodes: ['OPS'], warehouseId: null }
  userDialog.visible = true
}

async function saveUser() {
  await systemApi.saveUser(userDialog.form)
  ElMessage.success('已保存')
  userDialog.visible = false
  loadUsers()
}

async function resetPassword(row: any) {
  const { value } = await ElMessageBox.prompt('请输入新密码（留空默认 123456）', '重置密码')
  await systemApi.resetUserPassword(row.id, value || undefined)
  ElMessage.success('密码已重置')
}

async function toggle(row: any) {
  await systemApi.userStatus(row.id, row.status === 'active' ? 'inactive' : 'active')
  ElMessage.success('已更新')
  loadUsers()
}

function openRole(row?: any) {
  roleDialog.form = row ? { ...row } : { roleCode: '', roleName: '', description: '', dataScope: 'ALL', status: 'active' }
  roleDialog.visible = true
}

async function saveRole() {
  await systemApi.saveRole(roleDialog.form)
  ElMessage.success('已保存')
  roleDialog.visible = false
  roles.value = await systemApi.roles() as any[]
}

async function removeRole(row: any) {
  await ElMessageBox.confirm(`确认删除角色「${row.roleName}」？`, '删除确认', { type: 'warning' })
  await systemApi.deleteRole(row.id)
  ElMessage.success('已删除')
  roles.value = await systemApi.roles() as any[]
}

onMounted(loadAll)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>


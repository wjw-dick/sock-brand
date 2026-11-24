<template>
  <div class="page">
    <PageHeader title="平台账号" sub="平台超管 / 运营 / 财务三类角色，与租户角色彻底隔离">
      <template #actions>
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新增账号</el-button>
      </template>
    </PageHeader>
    <div class="card">
      <el-table v-loading="loading" :data="rows" stripe border>
        <el-table-column prop="username" label="账号" width="140" />
        <el-table-column prop="nickname" label="姓名" width="140" />
        <el-table-column prop="roleCode" label="平台角色" width="160">
          <template #default="{ row }">{{ roleLabel(row.roleCode) }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="150" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><StatusTag :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="最后登录" width="170">
          <template #default="{ row }">{{ dt(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="edit(row)">编辑</el-button>
            <el-button text type="warning" size="small" @click="reset(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
                       layout="total, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.form.id ? '编辑平台账号' : '新增平台账号'" width="520px">
      <el-form :model="dialog.form" label-width="100px">
        <el-form-item label="账号" required><el-input v-model="dialog.form.username" :disabled="!!dialog.form.id" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="dialog.form.nickname" /></el-form-item>
        <el-form-item label="平台角色">
          <el-select v-model="dialog.form.roleCode" style="width: 100%">
            <el-option label="平台超管" value="PLATFORM_SUPER" />
            <el-option label="平台运营" value="PLATFORM_OPS" />
            <el-option label="平台财务" value="PLATFORM_FINANCE" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号"><el-input v-model="dialog.form.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="dialog.form.email" /></el-form-item>
        <el-form-item v-if="!dialog.form.id" label="初始密码"><el-input v-model="dialog.form.password" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="dialog.form.status">
            <el-radio-button value="active">启用</el-radio-button>
            <el-radio-button value="inactive">停用</el-radio-button>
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

function roleLabel(code: string) {
  return { PLATFORM_SUPER: '平台超管', PLATFORM_OPS: '平台运营', PLATFORM_FINANCE: '平台财务' }[code] || code
}

async function load() {
  loading.value = true
  try {
    const data: any = await platformApi.users(query)
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  dialog.form = { username: '', nickname: '', roleCode: 'PLATFORM_OPS', phone: '', email: '', password: '123456', status: 'active' }
  dialog.visible = true
}

function edit(row: any) {
  dialog.form = { ...row }
  dialog.visible = true
}

async function save() {
  if (!dialog.form.username) {
    ElMessage.warning('请填写账号')
    return
  }
  await platformApi.saveUser(dialog.form)
  ElMessage.success('已保存')
  dialog.visible = false
  load()
}

async function reset(row: any) {
  const { value } = await ElMessageBox.prompt('请输入新密码（留空默认 123456）', '重置密码', {
    inputPlaceholder: '新密码', confirmButtonText: '确认重置'
  })
  await platformApi.resetUserPassword(row.id, value || undefined)
  ElMessage.success('密码已重置')
}

onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>

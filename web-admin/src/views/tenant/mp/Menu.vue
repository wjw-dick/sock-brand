﻿﻿﻿<template>
  <div class="page">
    <PageHeader title="公众号菜单" sub="发布闸门：保存配置 → 保存并发布 → 清空（二次确认）；层级校验一级 ≤3、二级 ≤5">
      <template #actions>
        <el-button @click="save">保存草稿</el-button>
        <el-button type="primary" @click="publish">发布到微信</el-button>
        <el-button type="danger" plain @click="clear">清空菜单</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="toolbar">
        <el-select v-model="appId" placeholder="选择公众号" style="width: 260px" @change="load">
          <el-option v-for="a in accounts" :key="a.appId" :label="a.name + '（' + a.appId + '）'" :value="a.appId" />
        </el-select>
        <el-tag :type="status === 'PUBLISHED' ? 'success' : 'info'" size="small">{{ status }}</el-tag>
        <div class="grow" />
        <el-button text type="primary" @click="$router.push('/tenant/system/menu')">去菜单可视化编辑</el-button>
      </div>

      <div class="split" style="grid-template-columns: minmax(0, 1.4fr) minmax(280px, 1fr)">
        <div>
          <JsonEditor v-model="menuJson" :rows="20" placeholder='{"button":[...]}' />
          <div class="form-tip">
            发布后需重新进入公众号会话或取消关注再关注才能看到新菜单。编辑入口统一在菜单可视化，本页只负责发布闸门。
          </div>
        </div>
        <div class="preview">
          <div class="preview-title">菜单预览</div>
          <div class="phone">
            <div class="phone-body">
              <div class="chat-msg">孔雀鸟袜业：欢迎关注</div>
              <div class="wx-menu">
                <div v-for="(b, i) in previewButtons" :key="i" class="wx-item">
                  {{ b.name }}
                  <div v-if="b.sub_button?.length" class="sub-list">
                    <div v-for="(s, j) in b.sub_button" :key="j">{{ s.name }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../../components/PageHeader.vue'
import JsonEditor from '../../../components/JsonEditor.vue'
import { mpApi } from '../../../api'

const accounts = ref<any[]>([])
const appId = ref('')
const menuJson = ref('')
const status = ref('DRAFT')

const previewButtons = computed(() => {
  try {
    const body = JSON.parse(menuJson.value || '{}')
    return Array.isArray(body.button) ? body.button : []
  } catch {
    return []
  }
})

async function load() {
  if (!appId.value) return
  const data: any = await mpApi.menu(appId.value)
  menuJson.value = data.menuJson || JSON.stringify({
    button: [
      { type: 'view', name: '品牌官网', url: 'https://demo.sockbrand.com' },
      {
        name: '选购袜子',
        sub_button: [
          { type: 'view', name: '新品推荐', url: 'https://demo.sockbrand.com/products' },
          { type: 'miniprogram', name: '小程序商城', appid: 'wx-demo-user-2026', pagepath: 'pages/index/index' }
        ]
      },
      { type: 'click', name: '合作咨询', key: 'contact' }
    ]
  }, null, 2)
  status.value = data.status || 'DRAFT'
}

async function save() {
  await mpApi.saveMenu({ appId: appId.value, menuJson: menuJson.value })
  ElMessage.success('草稿已保存')
  status.value = 'DRAFT'
}

async function publish() {
  const result: any = await mpApi.publishMenu(appId.value)
  ElMessage.success(result.message || '发布成功')
  status.value = 'PUBLISHED'
}

async function clear() {
  await ElMessageBox.confirm(
    '清空后线上菜单将立即消失，且不可恢复。确认清空？', '清空菜单（二次确认）',
    { type: 'warning', confirmButtonText: '确认清空', confirmButtonClass: 'el-button--danger' }
  )
  await mpApi.clearMenu(appId.value)
  ElMessage.success('已清空')
  menuJson.value = ''
  status.value = 'DRAFT'
}

onMounted(async () => {
  accounts.value = await mpApi.accounts() as any[]
  appId.value = accounts.value.find((a: any) => a.accountType === 'MP')?.appId || ''
  load()
})
</script>

<style scoped>
.preview { border: 1px solid var(--line); border-radius: 8px; padding: 12px; background: #fafcff; }
.preview-title { font-size: 12px; color: var(--muted); margin-bottom: 10px; }
.phone { width: 260px; margin: 0 auto; border: 8px solid #1f2937; border-radius: 26px; background: #eef1f6; padding: 10px 6px 6px; }
.phone-body { background: #fff; border-radius: 12px; min-height: 360px; position: relative; padding: 10px; }
.chat-msg { background: #e8f1ff; color: #1f4f9c; font-size: 11px; padding: 8px 10px; border-radius: 8px; width: fit-content; }
.wx-menu { position: absolute; left: 0; right: 0; bottom: 0; display: flex; border-top: 1px solid var(--line); }
.wx-item { flex: 1; text-align: center; font-size: 11px; padding: 10px 2px; border-right: 1px solid var(--line); position: relative; }
.wx-item:last-child { border-right: none; }
.sub-list { position: absolute; bottom: 100%; left: 0; right: 0; background: #fff; border: 1px solid var(--line); border-radius: 6px; padding: 4px; box-shadow: 0 -4px 12px rgba(0,0,0,.06); }
.sub-list div { padding: 6px 2px; font-size: 11px; }
</style>


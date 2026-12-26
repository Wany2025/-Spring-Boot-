<template>
  <div class="app-page admin-login-logs">
    <div class="surface panel">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名"
          class="kw"
          clearable
          :prefix-icon="Search"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <el-select v-model="statusFilter" placeholder="状态" clearable class="status-select" @change="load(1)">
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="ip" label="IP" width="140" />
        <el-table-column label="浏览器 / 设备" min-width="180">
          <template #default="{ row }">
            <span v-if="parseUA(row.userAgent).browser" class="ua-text">
              <el-icon :size="14" class="ua-icon"><Monitor /></el-icon>
              {{ parseUA(row.userAgent).browser }}
              <span class="ua-os">· {{ parseUA(row.userAgent).os }}</span>
            </span>
            <span v-else class="ua-muted">未知</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 1" type="success" size="small">成功</el-tag>
            <el-tag v-else type="danger" size="small">失败</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="msg" label="说明" min-width="140" show-overflow-tooltip />
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="load()"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Search, Monitor } from '@element-plus/icons-vue'
import { adminApi } from '@/api'

const keyword = ref('')
const statusFilter = ref<number | undefined>(undefined)
const list = ref<any[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(20)
const total = ref(0)

function fmtTime(t?: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

function parseUA(ua?: string): { browser: string; os: string } {
  if (!ua) return { browser: '', os: '' }
  // 操作系统
  let os = '未知系统'
  if (/Windows NT 10/.test(ua)) os = 'Windows'
  else if (/Mac OS X/.test(ua)) os = 'macOS'
  else if (/Android/.test(ua)) os = 'Android'
  else if (/iPhone|iPad/.test(ua)) os = 'iOS'
  else if (/Linux/.test(ua)) os = 'Linux'

  // 浏览器
  let browser = '未知浏览器'
  if (/Edg\//.test(ua)) browser = 'Edge'
  else if (/Chrome\//.test(ua)) browser = 'Chrome'
  else if (/Firefox\//.test(ua)) browser = 'Firefox'
  else if (/Safari\//.test(ua) && /Version\//.test(ua)) browser = 'Safari'
  else if (/MicroMessenger/.test(ua)) browser = '微信'

  return { browser, os }
}

async function load(targetPage?: number) {
  if (targetPage) page.value = targetPage
  loading.value = true
  try {
    const r = await adminApi.loginLogs(
      page.value,
      size.value,
      keyword.value.trim() || undefined,
      statusFilter.value
    )
    list.value = r.list || []
    total.value = r.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(() => load())
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.toolbar .kw {
  width: 240px;
}
.toolbar .status-select {
  width: 120px;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
.ua-text {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--kb-text);
}
.ua-icon {
  color: var(--kb-muted);
}
.ua-os {
  color: var(--kb-muted);
  font-size: 12px;
}
.ua-muted {
  color: var(--kb-muted);
  font-size: 13px;
}
</style>

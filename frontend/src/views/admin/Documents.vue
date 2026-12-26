<template>
  <div class="app-page admin-documents">
    <div class="surface panel">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索文档标题"
          class="kw"
          clearable
          :prefix-icon="Search"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <el-select v-model="spaceFilter" placeholder="按空间筛选" clearable class="filter-select" @change="load(1)">
          <el-option v-for="s in allSpaces" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-select v-model="creatorFilter" placeholder="按作者筛选" clearable class="filter-select" @change="load(1)">
          <el-option v-for="u in allUsers" :key="u.id" :label="u.realName || u.username" :value="u.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="文档标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="spaceName" label="所属空间" width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.spaceName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="creatorName" label="作者" width="120">
          <template #default="{ row }">{{ row.creatorName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="browseCount" label="浏览" width="80" />
        <el-table-column prop="downloadCount" label="下载" width="80" />
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'

const keyword = ref('')
const spaceFilter = ref<number | undefined>(undefined)
const creatorFilter = ref<number | undefined>(undefined)
const allSpaces = ref<any[]>([])
const allUsers = ref<any[]>([])
const list = ref<any[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

function fmtTime(t?: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

async function load(targetPage?: number) {
  if (targetPage) page.value = targetPage
  loading.value = true
  try {
    const r = await adminApi.listDocuments(
      page.value,
      size.value,
      keyword.value.trim() || undefined,
      spaceFilter.value,
      creatorFilter.value
    )
    list.value = r.list || []
    total.value = r.total || 0
  } finally {
    loading.value = false
  }
}

async function loadFilters() {
  // 拉空间和用户列表用于下拉筛选
  const [sp, us] = await Promise.all([
    adminApi.listSpaces(1, 200),
    adminApi.users(1, 200)
  ])
  allSpaces.value = sp.list || []
  allUsers.value = us.list || []
}

async function onDelete(row: any) {
  try {
    await ElMessageBox.confirm(
      `确定要删除文档「${row.title}」吗？删除后不可恢复。`,
      '提示', { type: 'warning' }
    )
  } catch { return }
  await adminApi.deleteDocument(row.id)
  ElMessage.success('文档已删除')
  load()
}

onMounted(() => {
  load()
  loadFilters()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.toolbar .kw {
  width: 240px;
}
.toolbar .filter-select {
  width: 160px;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>

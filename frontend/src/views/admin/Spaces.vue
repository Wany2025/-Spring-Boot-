<template>
  <div class="app-page admin-spaces">
    <div class="surface panel">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索空间名称 / 描述"
          class="kw"
          clearable
          :prefix-icon="Search"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <el-button type="primary" :icon="Search" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="空间名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.visibility === 0" size="small" type="info">私有</el-tag>
            <el-tag v-else-if="row.visibility === 1" size="small" type="warning">公开</el-tag>
            <el-tag v-else size="small" type="primary">部门内</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deptName" label="所属部门" width="120">
          <template #default="{ row }">{{ row.deptName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="ownerName" label="创建者" width="100">
          <template #default="{ row }">{{ row.ownerName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="memberCount" label="成员数" width="90" />
        <el-table-column prop="docCount" label="文档数" width="90" />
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

    <!-- 删除确认弹窗（3秒倒计时） -->
    <el-dialog v-model="deleteDialogVisible" title="删除空间" width="440px" :close-on-click-modal="false">
      <div v-if="currentSpace" class="delete-warning">
        <el-alert type="warning" :closable="false" show-icon>
          <template #title>
            确定要删除空间「{{ currentSpace.name }}」吗？
          </template>
          <div style="margin-top: 8px; font-size: 13px; color: #606266;">
            删除后将同时删除该空间下的 <b>{{ currentSpace.docCount || 0 }}</b> 篇文档，且<b style="color: #f56c6c;">不可恢复</b>。
          </div>
        </el-alert>
      </div>
      <template #footer>
        <el-button @click="deleteDialogVisible = false">取消</el-button>
        <el-button
          type="danger"
          :disabled="countdown > 0"
          @click="confirmDelete"
        >
          {{ countdown > 0 ? `确定删除 (${countdown}s)` : '确定删除' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'

const keyword = ref('')
const list = ref<any[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

const deleteDialogVisible = ref(false)
const currentSpace = ref<any>(null)
const countdown = ref(0)
let timer: number | null = null

function fmtTime(t?: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

async function load(targetPage?: number) {
  if (targetPage) page.value = targetPage
  loading.value = true
  try {
    const r = await adminApi.listSpaces(page.value, size.value, keyword.value.trim() || undefined)
    list.value = r.list || []
    total.value = r.total || 0
  } finally {
    loading.value = false
  }
}

function onDelete(row: any) {
  currentSpace.value = row
  countdown.value = 3
  deleteDialogVisible.value = true
  timer = window.setInterval(() => {
    countdown.value--
    if (countdown.value <= 0 && timer) {
      clearInterval(timer)
      timer = null
    }
  }, 1000)
}

async function confirmDelete() {
  if (!currentSpace.value) return
  await adminApi.deleteSpace(currentSpace.value.id)
  ElMessage.success('空间已删除')
  deleteDialogVisible.value = false
  load()
}

onMounted(() => load())
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.toolbar .kw {
  width: 280px;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
.delete-warning {
  padding: 8px 0;
}
</style>

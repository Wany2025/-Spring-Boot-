<template>
  <div class="app-page admin-users">
    <div class="surface panel">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名 / 姓名 / 邮箱"
          class="kw"
          clearable
          :prefix-icon="Search"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <el-button type="primary" :icon="Search" @click="load(1)">查询</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="32" class="avatar" :src="row.avatar || undefined">
                {{ (row.realName || row.username || '?').charAt(0).toUpperCase() }}
              </el-avatar>
              <div>
                <div class="u-name">{{ row.realName || row.username }}</div>
                <div class="u-sub muted">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="部门" width="160">
          <template #default="{ row }">
            <el-select
              v-model="row.deptId"
              size="small"
              placeholder="未分配"
              clearable
              @change="onChangeDept(row)"
            >
              <el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            <el-select v-model="row.role" size="small" :disabled="isCurrentUser(row)" @change="onChangeRole(row)">
              <el-option label="管理员" value="ADMIN" />
              <el-option label="空间主" value="OWNER" />
              <el-option label="成员" value="MEMBER" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 1" type="success" size="small">启用</el-tag>
            <el-tag v-else type="danger" size="small">禁用</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link :disabled="isCurrentUser(row) || row.role === 'ADMIN'" @click="onToggle(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button size="small" link :disabled="isCurrentUser(row)" @click="onResetPwd(row)">重置密码</el-button>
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
import type { AdminUserVO, Department } from '@/api/types'
import { useUserStore } from '@/stores/user'

const store = useUserStore()
const keyword = ref('')
const list = ref<AdminUserVO[]>([])
const departments = ref<Department[]>([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

function isCurrentUser(row: AdminUserVO) {
  return row.id === store.user?.id
}

function fmtTime(t?: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

async function load(targetPage?: number) {
  if (targetPage) page.value = targetPage
  loading.value = true
  try {
    const r = await adminApi.users(page.value, size.value, keyword.value.trim() || undefined)
    list.value = r.list || []
    total.value = r.total || 0
  } finally {
    loading.value = false
  }
}

async function onToggle(row: AdminUserVO) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      `确定${next === 1 ? '启用' : '禁用'}用户「${row.username}」吗？`,
      '提示', { type: 'warning' }
    )
  } catch { return }
  await adminApi.toggleUserStatus(row.id, next)
  ElMessage.success('操作成功')
  load()
}

async function onResetPwd(row: AdminUserVO) {
  try {
    const { value } = await ElMessageBox.prompt(
      `请输入「${row.username}」的新密码（至少 6 位）`,
      '重置密码',
      { inputPattern: /^.{6,}$/, inputErrorMessage: '至少 6 位' }
    )
    await adminApi.resetUserPassword(row.id, value)
    ElMessage.success('密码已重置')
  } catch { /* cancel */ }
}

async function onChangeRole(row: AdminUserVO) {
  try {
    await adminApi.updateUserRole(row.id, row.role)
    ElMessage.success('角色已更新')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
    load()
  }
}

async function onChangeDept(row: AdminUserVO) {
  try {
    await adminApi.updateUserDept(row.id, row.deptId ?? null)
    ElMessage.success('部门已更新')
    const d = departments.value.find((x) => x.id === row.deptId)
    row.deptName = d?.name
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
    load()
  }
}

async function loadDepts() {
  try {
    departments.value = await adminApi.listDepartments()
  } catch {
    departments.value = []
  }
}

onMounted(() => { loadDepts(); load() })
</script>

<style scoped>
.admin-users { padding: 0 var(--space-5) var(--space-6); }
.panel { border-radius: var(--kb-radius); padding: var(--space-4); }
.toolbar { display: flex; gap: var(--space-3); margin-bottom: var(--space-4); }
.kw { width: 320px; }
.user-cell { display: flex; align-items: center; gap: var(--space-2); }
.avatar { background: var(--kb-primary); color: #fff; flex-shrink: 0; }
.u-name { font-weight: 600; color: var(--kb-ink); font-size: var(--type-label); }
.u-sub { font-size: var(--type-caption); }
.muted { color: var(--kb-muted); }
.pager { margin-top: var(--space-4); display: flex; justify-content: flex-end; }
</style>

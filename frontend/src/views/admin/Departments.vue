<template>
  <div class="app-page admin-depts">
    <div class="surface panel">
      <div class="toolbar">
        <h3 class="title">部门管理</h3>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增部门</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="部门名称" min-width="200" />
        <el-table-column prop="code" label="部门编码" min-width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link @click="openEdit(row)">编辑</el-button>
            <el-button size="small" link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑部门' : '新增部门'" width="420px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="部门名" required>
          <el-input v-model="form.name" placeholder="如：产品部" />
        </el-form-item>
        <el-form-item label="编码">
          <el-input v-model="form.code" placeholder="如：PRODUCT（可选）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import type { Department } from '@/api/types'

const list = ref<Department[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const editing = ref<Department | null>(null)
const form = reactive({ name: '', code: '' })

async function load() {
  loading.value = true
  try {
    list.value = await adminApi.listDepartments()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  form.name = ''
  form.code = ''
  dialogVisible.value = true
}

function openEdit(row: Department) {
  editing.value = row
  form.name = row.name
  form.code = row.code || ''
  dialogVisible.value = true
}

async function doSave() {
  if (!form.name.trim()) return ElMessage.warning('请输入部门名')
  submitting.value = true
  try {
    if (editing.value) {
      await adminApi.updateDepartment(editing.value.id, form.name, form.code || undefined)
      ElMessage.success('已更新')
    } else {
      await adminApi.createDepartment(form.name, form.code || undefined)
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

async function onDelete(row: Department) {
  try {
    await ElMessageBox.confirm(`确定删除部门「${row.name}」吗？该部门下有用户时会被拒绝。`, '提示', { type: 'warning' })
  } catch { return }
  try {
    await adminApi.deleteDepartment(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.admin-depts { padding: 0 var(--space-5) var(--space-6); }
.panel { border-radius: var(--kb-radius); padding: var(--space-4); }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: var(--space-4); }
.title { margin: 0; font-size: var(--type-subtitle); color: var(--kb-ink); }
</style>

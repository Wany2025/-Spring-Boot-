<template>
  <div class="app-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的知识空间</h2>
        <p class="page-sub">按空间组织文档、目录与成员，权限随空间生效</p>
      </div>
      <div class="head-actions">
        <el-input
          v-model="filter"
          placeholder="筛选空间名称"
          :prefix-icon="Search"
          clearable
          style="width: 220px"
        />
        <el-button type="primary" :icon="Plus" @click="openCreate">新建空间</el-button>
      </div>
    </div>

    <el-row :gutter="16" v-loading="loading">
      <el-col :span="8" v-for="sp in filtered" :key="sp.id" style="margin-bottom: 16px">
        <el-card shadow="hover" class="space-card" @click="enter(sp.id)">
          <div class="card-head">
            <span class="card-icon"><el-icon :size="21"><FolderOpened /></el-icon></span>
            <el-tag size="small" :type="visType(sp.visibility)">{{ visText(sp.visibility) }}</el-tag>
            <el-tag v-if="sp.visibility === 2 && sp.deptName" size="small" type="info">{{ sp.deptName }}</el-tag>
          </div>
          <div class="card-title">{{ sp.name }}</div>
          <div class="card-desc">{{ sp.description || '暂无描述' }}</div>
          <div class="card-meta">
            <span><el-icon><User /></el-icon>{{ sp.ownerName }}</span>
            <span><el-icon><Document /></el-icon>{{ sp.docCount || 0 }} 文档</span>
            <span><el-icon><UserFilled /></el-icon>{{ sp.memberCount || 0 }} 成员</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="24" v-if="!loading && filtered.length === 0">
        <el-empty description="还没有空间，点击右上角创建第一个吧" />
      </el-col>
    </el-row>

    <el-dialog v-model="createVisible" title="新建知识空间" width="480px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="空间名称" required>
          <el-input v-model="form.name" placeholder="如：产品部知识库" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="可见性" required>
          <el-radio-group v-model="form.visibility">
            <el-radio :value="1">私有</el-radio>
            <el-radio :value="2">部门内</el-radio>
            <el-radio v-if="isAdminOrOwner" :value="3">公开</el-radio>
          </el-radio-group>
          <div v-if="!isAdminOrOwner" class="form-hint">普通员工仅可创建私有或部门内空间</div>
        </el-form-item>
        <el-form-item v-if="form.visibility === 2" label="所属部门" required>
          <el-select v-model="form.deptId" placeholder="选择部门" style="width: 100%" :disabled="!isAdminOrOwner">
            <el-option v-for="d in deptOptions" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
          <div v-if="!isAdminOrOwner" class="form-hint">普通员工仅可创建自己部门的空间</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Plus, FolderOpened, User, UserFilled, Document } from '@element-plus/icons-vue'
import { spaceApi, departmentApi } from '@/api'
import type { SpaceVO, Department } from '@/api/types'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const list = ref<SpaceVO[]>([])
const filter = ref('')

// 当前用户角色：ADMIN / OWNER 可创建公开空间 + 选任意部门；MEMBER 受限
const isAdminOrOwner = computed(() => {
  const r = store.user?.role
  return r === 'ADMIN' || r === 'OWNER'
})

const filtered = computed(() =>
  filter.value ? list.value.filter((s) => s.name.includes(filter.value)) : list.value
)

async function load() {
  loading.value = true
  try {
    list.value = await spaceApi.list()
  } finally {
    loading.value = false
  }
}
onMounted(load)

function enter(id: number) {
  router.push(`/spaces/${id}`)
}

const createVisible = ref(false)
const submitting = ref(false)
const form = reactive({ name: '', description: '', visibility: 3, deptId: undefined as number | undefined })
const departments = ref<Department[]>([])

// 普通员工只能选自己的部门；管理员/空间主可以选所有部门
const deptOptions = computed(() => {
  if (isAdminOrOwner.value) return departments.value
  const myDeptId = store.user?.deptId
  return departments.value.filter((d) => d.id === myDeptId)
})

async function loadDepts() {
  try {
    departments.value = await departmentApi.list()
  } catch {
    departments.value = []
  }
}
onMounted(() => { load(); loadDepts() })

function openCreate() {
  form.name = ''
  form.description = ''
  // 普通员工默认选"私有"；管理员/空间主默认选"公开"
  form.visibility = isAdminOrOwner.value ? 3 : 1
  // 普通员工选 DEPT 时自动填自己部门
  const myDeptId = store.user?.deptId
  form.deptId = myDeptId
  createVisible.value = true
}
async function doCreate() {
  if (!form.name.trim()) return ElMessage.warning('请输入空间名称')
  if (form.visibility === 2 && !form.deptId) return ElMessage.warning('部门内空间必须选择所属部门')
  submitting.value = true
  try {
    await spaceApi.create({
      name: form.name,
      description: form.description,
      visibility: form.visibility,
      deptId: form.visibility === 2 ? form.deptId : undefined
    })
    ElMessage.success('创建成功')
    createVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

function visText(v: number) {
  return v === 1 ? '私有' : v === 2 ? '部门内' : '公开'
}
function visType(v: number): 'danger' | 'warning' | 'success' {
  return v === 1 ? 'danger' : v === 2 ? 'warning' : 'success'
}
</script>

<style scoped>
.space-card {
  cursor: pointer;
  height: 172px;
  box-sizing: border-box;
  transition: transform var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard);
}
.space-card:hover {
  transform: translateY(-2px);
  border-color: var(--kb-primary-light-5);
  box-shadow: var(--kb-shadow-hover);
}
.card-head {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}
.form-hint {
  font-size: 12px;
  color: var(--kb-muted, #8892a6);
  margin-top: 4px;
  line-height: 1.4;
}
.card-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: var(--kb-primary-soft);
  color: var(--kb-primary);
}
.card-title {
  font-size: var(--type-subtitle);
  font-weight: 600;
  color: var(--kb-ink);
  margin-bottom: 6px;
}
.card-desc {
  color: var(--kb-muted);
  font-size: 13px;
  height: 38px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.card-meta {
  margin-top: 14px;
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--kb-muted);
}
.card-meta span { display: flex; align-items: center; gap: 4px; }
</style>

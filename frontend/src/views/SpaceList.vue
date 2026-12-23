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
            <el-radio :value="3">公开</el-radio>
          </el-radio-group>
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
import { spaceApi } from '@/api'
import type { SpaceVO } from '@/api/types'

const router = useRouter()
const loading = ref(false)
const list = ref<SpaceVO[]>([])
const filter = ref('')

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
const form = reactive({ name: '', description: '', visibility: 3 })
function openCreate() {
  form.name = ''
  form.description = ''
  form.visibility = 3
  createVisible.value = true
}
async function doCreate() {
  if (!form.name.trim()) return ElMessage.warning('请输入空间名称')
  submitting.value = true
  try {
    await spaceApi.create(form)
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
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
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

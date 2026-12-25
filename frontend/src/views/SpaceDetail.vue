<template>
  <div class="space-detail app-page">
    <div class="page-head" v-loading="loadingSpace">
      <div class="left">
        <el-button :icon="ArrowLeft" link @click="$router.push('/spaces')">返回</el-button>
        <h2 class="page-title">{{ space?.name }}</h2>
        <el-tag size="small" :type="visType(space?.visibility || 0)">{{ visText(space?.visibility || 0) }}</el-tag>
        <span class="muted">负责人：{{ space?.ownerName }}</span>
      </div>
      <div class="right">
        <el-button :icon="User" @click="membersVisible = true">成员 ({{ memberCount }})</el-button>
        <el-button type="primary" :icon="Plus" @click="showCreateDir('root')">新建目录</el-button>
        <el-button type="primary" :icon="Edit" v-if="canManage" @click="showEditSpace">编辑空间</el-button>
        <el-button type="danger" :icon="Delete" v-if="canManage" @click="removeSpace">删除空间</el-button>
      </div>
    </div>

    <el-row :gutter="12" class="body">
      <el-col :span="5">
        <el-card class="tree-card" shadow="never">
          <template #header>
            <div class="tree-head">
              <span>目录</span>
              <el-button link type="primary" :icon="Plus" @click="showCreateDir('root')">根目录</el-button>
            </div>
          </template>
          <el-tree
            ref="treeRef"
            :data="treeData"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            :expand-on-click-node="false"
            :current-node-key="currentDir"
            highlight-current
            default-expand-all
            @node-click="onNodeClick"
          >
            <template #default="{ data }">
              <span class="tree-node">
                <span class="node-label">{{ data.name }}</span>
                <el-dropdown trigger="click" @command="(c: string) => onDirCmd(c, data)" @click.stop>
                  <el-icon class="op"><MoreFilled /></el-icon>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="addChild" :icon="Plus">新建子目录</el-dropdown-item>
                      <el-dropdown-item command="rename" :icon="Edit">重命名</el-dropdown-item>
                      <el-dropdown-item command="delete" :icon="Delete">删除</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </span>
            </template>
          </el-tree>
        </el-card>
      </el-col>

      <el-col :span="19">
        <el-card shadow="never">
          <template #header>
            <div class="doc-head">
              <span>文档列表 · {{ currentDirName }}</span>
              <div class="doc-actions">
                <el-button size="small" :icon="Refresh" @click="loadDocs">刷新</el-button>
                <el-button size="small" type="primary" :icon="Document" @click="showCreateDoc">新建文档</el-button>
                <el-upload
                  :show-file-list="false"
                  :before-upload="beforeUpload"
                  :auto-upload="true"
                  accept=".md,.txt,.pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx"
                >
                  <el-button size="small" type="success" :icon="Upload">上传文档</el-button>
                </el-upload>
              </div>
            </div>
          </template>

          <el-table :data="docs" v-loading="loadingDocs" stripe>
            <el-table-column prop="title" label="标题" min-width="240">
              <template #default="{ row }">
                <el-link type="primary" @click="$router.push(`/documents/${row.id}`)">{{ row.title }}</el-link>
                <el-tag size="small" type="info" style="margin-left: 8px">{{ row.contentType === 'ONLINE_MD' ? '在线文档' : '上传文件' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="标签" min-width="140">
              <template #default="{ row }">
                <el-tag v-for="t in row.tags || []" :key="t" size="small" style="margin-right: 4px">{{ t }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="索引" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="esType(row.esIndexed)">{{ esText(row.esIndexed) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="browseCount" label="浏览" width="70" />
            <el-table-column prop="creatorName" label="创建人" width="100" />
            <el-table-column prop="updateTime" label="更新时间" width="160" />
            <el-table-column label="操作" width="240" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="View" @click="$router.push(`/documents/${row.id}`)">查看</el-button>
                <el-button
                  v-if="row.contentType === 'ONLINE_MD'"
                  link
                  type="primary"
                  :icon="Edit"
                  @click="$router.push(`/documents/${row.id}/edit`)"
                >编辑</el-button>
                <el-button link type="primary" :icon="Download" @click="onDownload(row)">下载</el-button>
                <el-dropdown trigger="click" @command="(c: string) => onDocCmd(c, row)" @click.stop>
                  <el-button link><el-icon><MoreFilled /></el-icon></el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="reindex" :icon="Refresh">重建索引</el-dropdown-item>
                      <el-dropdown-item command="delete" :icon="Delete">删除</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-if="page.total > 0"
            class="pager"
            v-model:current-page="page.page"
            v-model:page-size="page.size"
            :total="page.total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            @current-change="loadDocs"
            @size-change="loadDocs"
          />
        </el-card>
      </el-col>
    </el-row>

    <!-- 新建文档 -->
    <el-dialog v-model="createDocVisible" title="新建在线文档" width="460px">
      <el-form label-width="70px">
        <el-form-item label="标题" required>
          <el-input v-model="newDocTitle" placeholder="请输入文档标题" @keyup.enter="doCreateDoc" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDocVisible = false">取消</el-button>
        <el-button type="primary" @click="doCreateDoc">创建并编辑</el-button>
      </template>
    </el-dialog>

    <!-- 成员管理 -->
    <el-dialog v-model="membersVisible" title="空间成员" width="520px">
      <p v-if="space?.visibility === 3" class="muted" style="margin: 0 0 12px">公开空间：企业内所有成员均可访问，无需单独添加。</p>
      <div v-if="canManage && space?.visibility !== 3" class="add-member">
        <el-input
          v-model="searchKw"
          :prefix-icon="Search"
          placeholder="搜索姓名或用户名"
          clearable
          style="width: 260px; margin-bottom: 10px"
          @input="onSearchInput"
        />
        <div class="candidate-list">
          <div v-if="searching" class="muted" style="padding: 8px">搜索中...</div>
          <div v-else-if="candidates.length === 0" class="muted" style="padding: 8px">没有可邀请的用户</div>
          <div
            v-for="u in candidates"
            :key="u.id"
            class="candidate-item"
            :class="{ disabled: isAlreadyMember(u.id) }"
            @click="pickCandidate(u)"
          >
            <el-avatar :size="28" :src="u.avatar || undefined">
              {{ (u.realName || u.username || '?').charAt(0) }}
            </el-avatar>
            <span class="candidate-name">{{ u.realName || u.username }}</span>
            <span class="muted" style="font-size: 12px">@{{ u.username }}</span>
            <el-tag v-if="u.deptName" size="small" style="margin-left: auto">{{ u.deptName }}</el-tag>
            <el-tag v-if="isAlreadyMember(u.id)" size="small" type="success" style="margin-left: auto">已加入</el-tag>
          </div>
        </div>
        <div class="muted" style="font-size: 12px; margin-top: 8px">
          {{ space?.visibility === 2 ? '部门内空间：仅可邀请本部门成员' : '私有空间：可邀请任意员工' }}
        </div>
      </div>
      <el-table :data="members" style="margin-top: 12px">
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="realName" label="姓名" />
        <el-table-column prop="role" label="角色">
          <template #default="{ row }">
            <el-tag size="small">{{ row.role === 'OWNER' ? '空间主' : row.role === 'ADMIN' ? '管理员' : '成员' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" v-if="canManage && space?.visibility !== 3">
          <template #default="{ row }">
            <el-button v-if="row.id !== space?.ownerId" link type="danger" @click="removeMember(row.id)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 编辑空间 -->
    <el-dialog v-model="editVisible" title="编辑空间" width="460px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="空间名称"><el-input v-model="editForm.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="editForm.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="可见性">
          <el-radio-group v-model="editForm.visibility">
            <el-radio :value="1">私有</el-radio>
            <el-radio :value="2">部门内</el-radio>
            <el-radio :value="3">公开</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="doEditSpace">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, Plus, Edit, Delete, User, Refresh, Document, Upload, Download, MoreFilled, Search, View
} from '@element-plus/icons-vue'
import { directoryApi, documentApi, spaceApi, userApi } from '@/api'
import { downloadFile } from '@/api/request'
import { useUserStore } from '@/stores/user'
import type { DirectoryVO, DocVO, SpaceVO, UserVO } from '@/api/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const spaceId = computed(() => Number(route.params.id))

const space = ref<SpaceVO | null>(null)
const members = ref<UserVO[]>([])
const memberCount = ref(0)
const loadingSpace = ref(false)
const canManage = computed(() => {
  const u = store.user
  return u?.role === 'ADMIN' || space.value?.ownerId === u?.id
})

async function loadSpace() {
  loadingSpace.value = true
  try {
    space.value = await spaceApi.detail(spaceId.value)
    members.value = await spaceApi.members(spaceId.value)
    memberCount.value = members.value.length
  } finally {
    loadingSpace.value = false
  }
}

// 目录树
const treeRef = ref<any>()
const treeData = ref<any[]>([])
const currentDir = ref<number>(0)
const currentDirName = ref('未分类')

function dirStorageKey() {
  return `kb_current_dir_${spaceId.value}`
}

async function loadTree() {
  const roots = await directoryApi.tree(spaceId.value)
  const uncat = { id: 0, name: '未分类', children: [] }
  treeData.value = [uncat, ...roots]
  await nextTick()
  // 从文档详情/编辑页返回时恢复上次选中的目录，避免回到“未分类”后看不到刚建的文档
  const saved = Number(sessionStorage.getItem(dirStorageKey()) || 0)
  selectDir(findNode(treeData.value, saved) ? saved : 0)
}

function selectDir(id: number) {
  currentDir.value = id
  sessionStorage.setItem(dirStorageKey(), String(id))
  const node = findNode(treeData.value, id)
  currentDirName.value = node?.name || '未分类'
  treeRef.value?.setCurrentKey(id)
  loadDocs()
}

function findNode(list: any[], id: number): any {
  for (const n of list) {
    if (n.id === id) return n
    if (n.children?.length) {
      const f = findNode(n.children, id)
      if (f) return f
    }
  }
  return null
}

function onNodeClick(data: any) {
  selectDir(data.id)
}

async function onDirCmd(cmd: string, data: DirectoryVO) {
  if (cmd === 'addChild') {
    const { value } = await ElMessageBox.prompt('请输入目录名称', '新建子目录', { inputPattern: /.+/, inputErrorMessage: '名称不能为空' })
    await directoryApi.create({ spaceId: spaceId.value, parentId: data.id, name: value })
    ElMessage.success('已创建')
    loadTree()
  } else if (cmd === 'rename') {
    const { value } = await ElMessageBox.prompt('请输入新名称', '重命名', { inputValue: data.name, inputPattern: /.+/, inputErrorMessage: '名称不能为空' })
    await directoryApi.rename(data.id, value)
    ElMessage.success('已重命名')
    loadTree()
  } else if (cmd === 'delete') {
    await ElMessageBox.confirm('确认删除该目录？目录下文档不会被删除。', '提示', { type: 'warning' })
    await directoryApi.remove(data.id)
    if (currentDir.value === data.id) selectDir(0)
    ElMessage.success('已删除')
    loadTree()
  }
}

async function showCreateDir(kind: string) {
  const parentId = kind === 'root' ? 0 : currentDir.value
  const { value } = await ElMessageBox.prompt('请输入目录名称', '新建目录', { inputPattern: /.+/, inputErrorMessage: '名称不能为空' })
  await directoryApi.create({ spaceId: spaceId.value, parentId, name: value })
  ElMessage.success('已创建')
  loadTree()
}

// 文档
const docs = ref<DocVO[]>([])
const loadingDocs = ref(false)
const page = reactive({ page: 1, size: 10, total: 0 })

async function loadDocs() {
  loadingDocs.value = true
  try {
    const res = await documentApi.list(spaceId.value, currentDir.value, page.page, page.size)
    docs.value = res.list
    page.total = res.total
  } finally {
    loadingDocs.value = false
  }
}

const createDocVisible = ref(false)
const newDocTitle = ref('')
function showCreateDoc() {
  if (currentDir.value === null) currentDir.value = 0
  newDocTitle.value = ''
  createDocVisible.value = true
}
async function doCreateDoc() {
  if (!newDocTitle.value.trim()) return ElMessage.warning('请输入标题')
  const doc = await documentApi.create({
    spaceId: spaceId.value,
    directoryId: currentDir.value,
    title: newDocTitle.value.trim(),
    content: `# ${newDocTitle.value.trim()}\n\n在此开始编写...`,
    tags: []
  })
  createDocVisible.value = false
  router.push(`/documents/${doc.id}/edit`)
}

function beforeUpload(file: File) {
  documentApi.upload(spaceId.value, currentDir.value, undefined, file)
    .then(() => {
      ElMessage.success('上传成功，正在解析索引')
      loadDocs()
    })
  return false
}

async function onDownload(row: DocVO) {
  const ext = row.fileType ? `.${row.fileType}` : '.md'
  downloadFile(documentApi.downloadUrl(row.id), row.title + ext)
}

async function onDocCmd(cmd: string, row: DocVO) {
  if (cmd === 'reindex') {
    await documentApi.reindex(row.id)
    ElMessage.success('已触发重建索引')
    loadDocs()
  } else if (cmd === 'delete') {
    await ElMessageBox.confirm(`确认删除文档「${row.title}」？`, '提示', { type: 'warning' })
    await documentApi.remove(row.id)
    ElMessage.success('已删除')
    loadDocs()
  }
}

// 成员
const membersVisible = ref(false)
const newMemberId = ref<number | null>(null)
const searchKw = ref('')
const candidates = ref<UserVO[]>([])
const searching = ref(false)
let searchTimer: number | undefined

// 候选成员过滤规则：DEPT 空间只列本部门；PRIVATE 列所有
function candidateDeptFilter(): number | undefined {
  return space.value?.visibility === 2 ? space.value?.deptId ?? undefined : undefined
}

async function loadCandidates() {
  searching.value = true
  try {
    candidates.value = await userApi.search(searchKw.value || undefined, candidateDeptFilter())
  } finally {
    searching.value = false
  }
}

function onSearchInput() {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(loadCandidates, 300)
}

function isAlreadyMember(uid: number): boolean {
  return members.value.some((m) => m.id === uid)
}

function pickCandidate(u: UserVO) {
  if (isAlreadyMember(u.id)) return
  newMemberId.value = u.id
  addMember()
}

async function addMember() {
  if (!newMemberId.value) return
  await spaceApi.addMember(spaceId.value, newMemberId.value)
  ElMessage.success('已添加')
  newMemberId.value = null
  searchKw.value = ''
  await loadSpace()
  await loadCandidates()
}

watch(membersVisible, (v) => {
  if (v && space.value?.visibility !== 3) {
    searchKw.value = ''
    loadCandidates()
  }
})
async function removeMember(uid: number) {
  await ElMessageBox.confirm('确认移除该成员？', '提示', { type: 'warning' })
  await spaceApi.removeMember(spaceId.value, uid)
  ElMessage.success('已移除')
  loadSpace()
}

// 编辑空间
const editVisible = ref(false)
const editForm = reactive({ name: '', description: '', visibility: 3 })
function showEditSpace() {
  if (!space.value) return
  editForm.name = space.value.name
  editForm.description = space.value.description || ''
  editForm.visibility = space.value.visibility
  editVisible.value = true
}
async function doEditSpace() {
  await spaceApi.update(spaceId.value, editForm)
  ElMessage.success('已保存')
  editVisible.value = false
  loadSpace()
}
async function removeSpace() {
  await ElMessageBox.confirm(`确认删除空间「${space.value?.name}」？该操作不可恢复！`, '危险操作', { type: 'error' })
  await spaceApi.remove(spaceId.value)
  ElMessage.success('已删除')
  router.push('/spaces')
}

function visText(v: number) {
  return v === 1 ? '私有' : v === 2 ? '部门内' : '公开'
}
function visType(v: number): 'danger' | 'warning' | 'success' {
  return v === 1 ? 'danger' : v === 2 ? 'warning' : 'success'
}
function esText(s?: number) {
  return s === 1 ? '已索引' : s === 2 ? '失败' : '未索引'
}
function esType(s?: number): 'success' | 'danger' | 'info' {
  return s === 1 ? 'success' : s === 2 ? 'danger' : 'info'
}

// 关键修复：每次进入空间详情都重新拉数据
watch(() => route.fullPath, () => {
  page.page = 1
  loadSpace()
  loadTree()
}, { immediate: true })
</script>

<style scoped>
.space-detail {
  display: flex;
  flex-direction: column;
  height: 100%;
}
.page-head { align-items: center; margin-bottom: 16px; flex-shrink: 0; }
.page-head .left { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.page-head .right { display: flex; gap: 8px; }
.page-title { margin: 0; font-size: 20px; }
.body { flex: 1; min-height: 0; margin: 0; }
.tree-card { height: 100%; overflow-y: auto; }
.tree-head { display: flex; justify-content: space-between; align-items: center; }
.tree-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  padding-right: 8px;
}
.node-label { flex: 1; }
.op { cursor: pointer; opacity: 0.5; }
.op:hover { opacity: 1; }
.doc-head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: var(--space-2); }
.doc-actions { display: flex; align-items: center; flex-wrap: wrap; justify-content: flex-end; gap: var(--space-2); }
.doc-actions .el-button + .el-button { margin-left: 0; }
.pager { margin-top: 16px; justify-content: flex-end; display: flex; }
.add-member { display: block; }
.candidate-list {
  border: 1px solid var(--kb-border, #e5e7eb);
  border-radius: 6px;
  max-height: 260px;
  overflow-y: auto;
}
.candidate-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  cursor: pointer;
  transition: background-color 0.15s;
}
.candidate-item:hover { background-color: var(--kb-primary-light-9, #f0f5ff); }
.candidate-item.disabled { opacity: 0.55; cursor: not-allowed; }
.candidate-name { font-weight: 500; color: var(--kb-ink, #1f2937); }
</style>
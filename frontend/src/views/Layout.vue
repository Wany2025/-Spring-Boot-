<template>
  <div class="app-shell">
    <aside class="sidebar">
      <router-link to="/spaces" class="brand">
        <span class="brand-mark"><el-icon :size="20"><Collection /></el-icon></span>
        <span class="brand-text">
          <strong>知库</strong>
          <small>Enterprise knowledge base</small>
        </span>
      </router-link>

      <nav class="side-nav">
        <div class="nav-label">工作区</div>
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: activeNav === item.path }"
        >
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
          <span v-if="item.path === '/rag'" class="nav-dot" />
        </router-link>
      </nav>

      <div class="side-foot">
        <div class="side-note">
          <el-icon :size="16"><Lock /></el-icon>
          <span>检索结果按空间权限过滤</span>
        </div>
        <div class="side-version">MVP v1.0 · 毕业设计</div>
      </div>
    </aside>

    <div class="main-shell">
      <header class="topbar">
        <div class="crumb">
          <span class="crumb-root">{{ sectionName }}</span>
          <el-icon :size="12"><ArrowRight /></el-icon>
          <span class="crumb-current">{{ pageName }}</span>
        </div>

        <div class="top-actions">
          <el-input
            v-model="keyword"
            placeholder="搜索文档或提出问题"
            class="global-search"
            :prefix-icon="Search"
            clearable
            @keyup.enter="goSearch"
          />
          <el-dropdown @command="onCommand">
            <span class="user-chip">
              <el-avatar :size="32" class="avatar">{{ avatarText }}</el-avatar>
              <span class="user-meta">
                <strong>{{ store.user?.realName || store.user?.username }}</strong>
                <small>{{ roleText }}</small>
              </span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout" :icon="SwitchButton">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component, route: r }">
          <transition name="fade" mode="out-in">
            <component :is="Component" :key="`${String(r.name)}-${String(r.params.id || '')}`" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Collection, FolderOpened, ChatDotRound, Search, Lock,
  ArrowRight, ArrowDown, SwitchButton
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
store.restoreUser()

const navItems = [
  { path: '/spaces', label: '知识空间', icon: FolderOpened },
  { path: '/search', label: '全局检索', icon: Search },
  { path: '/rag', label: '智能问答', icon: ChatDotRound }
]

const activeNav = computed(() => {
  const p = route.path
  if (p.startsWith('/rag')) return '/rag'
  if (p.startsWith('/search')) return '/search'
  return '/spaces'
})
const sectionName = computed(() => navItems.find((i) => i.path === activeNav.value)?.label || '工作区')
const pageName = computed(() => {
  const name = route.name as string
  if (name === 'SpaceList') return '空间总览'
  if (name === 'SpaceDetail') return '空间详情'
  if (name === 'DocDetail') return '文档详情'
  if (name === 'DocEditor') return '编辑文档'
  if (name === 'Search') return '检索结果'
  if (name === 'Rag') return '对话'
  return '概览'
})
const avatarText = computed(() => (store.user?.realName || store.user?.username || '?').charAt(0).toUpperCase())
const roleText = computed(() => {
  const r = store.user?.role
  if (r === 'ADMIN') return '管理员'
  if (r === 'OWNER') return '空间主'
  return '成员'
})

const keyword = ref('')
function goSearch() {
  router.push({ path: '/search', query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {} })
}

async function onCommand(cmd: string) {
  if (cmd !== 'logout') return
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  store.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.app-shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
}
.sidebar {
  width: var(--app-side-w);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: #1d2140;
  color: #fff;
  padding: 0 14px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  height: var(--app-header-h);
  padding: 0 8px;
  color: #fff;
}
.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #6d63f5, #4f46e5);
  box-shadow: 0 6px 16px rgba(79, 70, 229, 0.45);
}
.brand-text { display: flex; flex-direction: column; line-height: 1.25; }
.brand-text strong { font-size: 17px; font-weight: 600; letter-spacing: 1px; }
.brand-text small { font-size: 10px; color: #9ea5c9; letter-spacing: 0.4px; }

.side-nav { flex: 1; padding-top: 18px; }
.nav-label {
  font-size: 11px;
  color: #858db8;
  letter-spacing: 1px;
  padding: 0 12px;
  margin-bottom: 10px;
}
.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  height: 44px;
  padding: 0 12px;
  margin-bottom: 4px;
  border-radius: var(--kb-radius-sm);
  color: #c3c8e0;
  font-size: 14px;
  transition: background 0.18s, color 0.18s;
}
.nav-item:hover { background: rgba(255, 255, 255, 0.07); color: #fff; }
.nav-item.active { background: rgba(109, 99, 245, 0.22); color: #fff; font-weight: 500; }
.nav-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 11px;
  bottom: 11px;
  width: 3px;
  border-radius: 3px;
  background: #8b83ff;
}
.nav-dot {
  margin-left: auto;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #6ee7b7;
}

.side-foot { padding: 0 8px 18px; }
.side-note {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px;
  border-radius: var(--kb-radius-sm);
  background: rgba(255, 255, 255, 0.06);
  color: #b8bfdd;
  font-size: 12px;
}
.side-version { margin-top: 12px; padding: 0 4px; font-size: 11px; color: #6f779e; }

.main-shell { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.topbar {
  height: var(--app-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 0 28px;
  background: var(--kb-surface);
  border-bottom: 1px solid var(--kb-border);
}
.crumb { display: flex; align-items: center; gap: 8px; font-size: 13px; white-space: nowrap; }
.crumb-root { color: var(--kb-muted); }
.crumb-current { color: var(--kb-ink); font-weight: 500; }
.top-actions { display: flex; align-items: center; gap: 20px; }
.global-search { width: 280px; }
.user-chip { display: flex; align-items: center; gap: 10px; cursor: pointer; outline: none; }
.avatar { background: var(--kb-primary); color: #fff; font-weight: 600; }
.user-meta { display: flex; flex-direction: column; line-height: 1.3; }
.user-meta strong { font-size: 13px; font-weight: 500; color: var(--kb-ink); }
.user-meta small { font-size: 11px; color: var(--kb-muted); }

.content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--kb-bg);
}

@media (max-width: 900px) {
  .sidebar { width: 64px; padding: 0 8px; }
  .brand-text, .nav-label, .nav-item span, .side-foot { display: none; }
  .brand { justify-content: center; padding: 0; }
  .nav-item { justify-content: center; padding: 0; }
  .global-search { width: 180px; }
}
</style>

<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ collapsed }">
      <router-link to="/spaces" class="brand">
        <span class="brand-mark"><el-icon :size="20"><Collection /></el-icon></span>
        <span class="brand-text">
          <strong>知库</strong>
          <small>Enterprise knowledge base</small>
        </span>
      </router-link>

      <nav class="side-nav">
        <router-link to="/home" class="nav-item" :class="{ active: activeNav === '/home' }">
          <el-icon :size="18"><House /></el-icon>
          <span>首页</span>
        </router-link>
        <router-link to="/spaces" class="nav-item" :class="{ active: activeNav === '/spaces' }">
          <el-icon :size="18"><FolderOpened /></el-icon>
          <span>知识空间</span>
        </router-link>
        <router-link to="/search" class="nav-item" :class="{ active: activeNav === '/search' }">
          <el-icon :size="18"><Search /></el-icon>
          <span>全局检索</span>
        </router-link>
        <router-link to="/rag" class="nav-item" :class="{ active: activeNav === '/rag' }">
          <el-icon :size="18"><ChatDotRound /></el-icon>
          <span>智能问答</span>
        </router-link>
        <router-link to="/favorites" class="nav-item" :class="{ active: activeNav === '/favorites' }">
          <el-icon :size="18"><Star /></el-icon>
          <span>我的收藏</span>
        </router-link>
        <router-link to="/profile" class="nav-item" :class="{ active: activeNav === '/profile' }">
          <el-icon :size="18"><User /></el-icon>
          <span>个人中心</span>
        </router-link>

        <!-- 后台管理：仅 ADMIN 可见。用 el-menu 包裹让 el-submenu 能正常工作 -->
        <el-menu
          v-if="isAdmin"
          class="admin-menu"
          :default-active="activeNav"
          :unique-opened="true"
        >
          <el-sub-menu index="admin-group">
            <template #title>
              <el-icon :size="18"><Setting /></el-icon>
              <span>后台管理</span>
            </template>
            <el-menu-item index="/admin" @click="router.push('/admin')">
              <el-icon :size="16"><DataAnalysis /></el-icon>
              <span>数据总览</span>
            </el-menu-item>
            <el-menu-item index="/admin/users" @click="router.push('/admin/users')">
              <el-icon :size="16"><UserFilled /></el-icon>
              <span>用户管理</span>
            </el-menu-item>
            <el-menu-item index="/admin/departments" @click="router.push('/admin/departments')">
              <el-icon :size="16"><OfficeBuilding /></el-icon>
              <span>部门管理</span>
            </el-menu-item>
            <el-menu-item index="/admin/spaces" @click="router.push('/admin/spaces')">
              <el-icon :size="16"><FolderOpened /></el-icon>
              <span>空间管理</span>
            </el-menu-item>
            <el-menu-item index="/admin/documents" @click="router.push('/admin/documents')">
              <el-icon :size="16"><Document /></el-icon>
              <span>文章管理</span>
            </el-menu-item>
            <el-menu-item index="/admin/login-logs" @click="router.push('/admin/login-logs')">
              <el-icon :size="16"><Tickets /></el-icon>
              <span>登录日志</span>
            </el-menu-item>
          </el-sub-menu>
        </el-menu>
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
          <el-button
            link
            class="collapse-btn"
            :icon="collapsed ? Expand : Fold"
            @click="toggleCollapse"
          />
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
              <el-avatar :size="32" class="avatar" :src="store.user?.avatar || undefined">{{ avatarText }}</el-avatar>
              <span class="user-meta">
                <strong>{{ store.user?.realName || store.user?.username }}</strong>
                <small>{{ roleText }}</small>
              </span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item>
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
  ArrowRight, ArrowDown, SwitchButton, Fold, Expand, User, Star, House,
  Setting, DataAnalysis, UserFilled, OfficeBuilding, Document, Tickets
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
store.restoreUser()
// 主动从后端拉一次最新用户信息，避免 localStorage 缓存的旧 role 导致
// 管理员看不到"后台管理"菜单等权限判断失效的问题
store.fetchMe().catch(() => { /* 未登录等情况由路由守卫处理 */ })

const collapsed = ref(localStorage.getItem('kb_side_collapsed') === '1')
function toggleCollapse() {
  collapsed.value = !collapsed.value
  localStorage.setItem('kb_side_collapsed', collapsed.value ? '1' : '0')
}

const sectionNameMap: Record<string, string> = {
  '/home': '首页',
  '/spaces': '知识空间',
  '/search': '全局检索',
  '/rag': '智能问答',
  '/favorites': '我的收藏',
  '/profile': '个人中心'
}

const activeNav = computed(() => {
  const p = route.path
  if (p.startsWith('/home')) return '/home'
  if (p.startsWith('/admin/users')) return '/admin/users'
  if (p.startsWith('/admin/departments')) return '/admin/departments'
  if (p.startsWith('/admin/spaces')) return '/admin/spaces'
  if (p.startsWith('/admin/documents')) return '/admin/documents'
  if (p.startsWith('/admin/login-logs')) return '/admin/login-logs'
  if (p.startsWith('/admin')) return '/admin'
  if (p.startsWith('/favorites')) return '/favorites'
  if (p.startsWith('/profile')) return '/profile'
  if (p.startsWith('/rag')) return '/rag'
  if (p.startsWith('/search')) return '/search'
  return '/spaces'
})
const sectionName = computed(() => sectionNameMap[activeNav.value] || '工作区')
const pageName = computed(() => {
  const name = route.name as string
  if (name === 'Home') return '首页'
  if (name === 'SpaceList') return '空间总览'
  if (name === 'SpaceDetail') return '空间详情'
  if (name === 'DocDetail') return '文档详情'
  if (name === 'DocEditor') return '编辑文档'
  if (name === 'Search') return '检索结果'
  if (name === 'Rag') return '智能问答'
  if (name === 'Profile') return '个人中心'
  if (name === 'Favorites') return '我的收藏'
  if (name === 'AdminDashboard') return '数据总览'
  if (name === 'AdminUsers') return '用户管理'
  if (name === 'AdminDepartments') return '部门管理'
  return '概览'
})
const avatarText = computed(() => (store.user?.realName || store.user?.username || '?').charAt(0).toUpperCase())
const isAdmin = computed(() => store.user?.role === 'ADMIN')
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
  if (cmd === 'profile') {
    router.push('/profile')
    return
  }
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
  background: var(--kb-shell);
  color: var(--kb-shell-text);
  padding: 0 var(--space-3);
  border-right: 1px solid var(--kb-shell-line);
  transition: width var(--dur-base) var(--ease-standard),
    padding var(--dur-base) var(--ease-standard);
}
.sidebar.collapsed { width: 64px; padding: 0 var(--space-2); }
.sidebar.collapsed .brand-text,
.sidebar.collapsed .nav-label,
.sidebar.collapsed .nav-item span,
.sidebar.collapsed .side-foot { display: none; }
.sidebar.collapsed .brand { justify-content: center; padding: 0; }
.sidebar.collapsed .nav-item { justify-content: center; padding: 0; }
.brand {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  height: var(--app-header-h);
  padding: 0 var(--space-2);
  border-bottom: 1px solid var(--kb-shell-line);
}
.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: var(--kb-radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--kb-shell-accent);
  background: var(--kb-shell-alt);
  border: 1px solid var(--kb-shell-line);
}
.brand-text { display: flex; flex-direction: column; line-height: 1.35; }
.brand-text strong { font-size: var(--type-subtitle); font-weight: 600; letter-spacing: 0.5px; }
.brand-text small { font-size: var(--type-caption); color: var(--kb-shell-muted); }

.side-nav { flex: 1; padding-top: var(--space-5); }
.nav-label {
  font-size: var(--type-caption);
  color: var(--kb-shell-muted);
  letter-spacing: 1px;
  padding: 0 var(--space-3);
  margin-bottom: var(--space-2);
}
.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  height: 44px;
  padding: 0 var(--space-3);
  margin-bottom: var(--space-1);
  border-radius: var(--kb-radius-sm);
  color: var(--kb-shell-muted);
  font-size: var(--type-body);
  transition: background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.nav-item:hover { background: var(--kb-shell-alt); color: var(--kb-shell-text); }
.nav-item.active {
  background: var(--kb-shell-alt);
  color: var(--kb-shell-text);
  font-weight: 600;
}
.nav-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 12px;
  bottom: 12px;
  width: 2px;
  border-radius: 2px;
  background: var(--kb-shell-accent);
}
.nav-item:focus-visible { outline-color: var(--kb-shell-accent); }

/* 后台管理 el-menu 整体去主题化，贴合侧边栏扁平风格 */
.admin-menu {
  margin-top: var(--space-2);
  padding-inline-start: 0;
  background: transparent !important;
  border-right: none !important;
  --el-menu-text-color: var(--kb-shell-muted);
  --el-menu-hover-bg-color: var(--kb-shell-alt);
  --el-menu-active-color: var(--kb-shell-text);
  --el-menu-bg-color: transparent;
  --el-menu-sub-item-bg-color: transparent;
}
.admin-menu :deep(.el-sub-menu__title),
.admin-menu :deep(.el-menu-item) {
  height: 44px; line-height: 44px;
  font-size: var(--type-body);
  border-radius: var(--kb-radius-sm);
  margin-bottom: 4px;
}
/* 父级分组行：左侧补回 var(--space-3) 与上方 nav-item 图标对齐，右侧留出箭头空间 */
.admin-menu :deep(.el-sub-menu__title) {
  padding-left: var(--space-3) !important;
  padding-right: 34px !important;
}
.admin-menu :deep(.el-menu-item) { padding-left: 0 !important; }
.admin-menu :deep(.el-sub-menu__title:hover) { background: var(--kb-shell-alt); color: var(--kb-shell-text); }
/* 内联展开的子菜单：缩进 + 左侧引导线，明确父子层级 */
.admin-menu :deep(.el-menu--inline) {
  margin-left: 22px;
  padding: 2px 0 2px 14px;
  border-left: 1px solid var(--kb-shell-line);
}
.admin-menu :deep(.el-menu-item) {
  position: relative;
  height: 38px; line-height: 38px;
  font-size: var(--type-label);
}
.admin-menu :deep(.el-menu-item.is-active) {
  background: var(--kb-shell-alt);
  color: var(--kb-shell-text);
  font-weight: 600;
}
/* 激活子项与顶部 nav-item 的左侧 accent 竖条保持一致 */
.admin-menu :deep(.el-menu-item.is-active)::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  bottom: 8px;
  width: 2px;
  border-radius: 2px;
  background: var(--kb-shell-accent);
}
.admin-menu :deep(.el-menu .el-menu) { background: transparent; }

.side-foot { padding: 0 var(--space-2) var(--space-5); }
.side-note {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--kb-shell-line);
  border-radius: var(--kb-radius-sm);
  color: var(--kb-shell-muted);
  font-size: var(--type-caption);
  line-height: 1.5;
}
.side-version {
  margin-top: var(--space-3);
  padding: 0 var(--space-1);
  font-size: var(--type-caption);
  color: var(--kb-shell-muted);
}

.main-shell { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.topbar {
  height: var(--app-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-5);
  padding: 0 var(--space-6);
  background: var(--kb-surface);
  border-bottom: 1px solid var(--kb-border);
}
.crumb {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--type-label);
  white-space: nowrap;
}
.collapse-btn { font-size: 18px; color: var(--kb-muted); }
.crumb-root { color: var(--kb-muted); }
.crumb-current { color: var(--kb-ink); font-weight: 500; }
.top-actions { display: flex; align-items: center; gap: var(--space-5); }
.global-search { width: 280px; }
.user-chip { display: flex; align-items: center; gap: var(--space-2); cursor: pointer; outline: none; }
.avatar { background: var(--kb-primary); color: #fff; font-weight: 600; }
.user-meta { display: flex; flex-direction: column; line-height: 1.35; }
.user-meta strong { font-size: var(--type-label); font-weight: 500; color: var(--kb-ink); }
.user-meta small { font-size: var(--type-caption); color: var(--kb-muted); }

.content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--kb-bg);
}

@media (max-width: 900px) {
  .sidebar { width: 64px; padding: 0 var(--space-2); }
  .brand-text, .nav-label, .nav-item span, .side-foot { display: none; }
  .brand { justify-content: center; padding: 0; }
  .nav-item { justify-content: center; padding: 0; }
  .global-search { width: 180px; }
}
</style>
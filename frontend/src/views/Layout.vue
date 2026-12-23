<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="header-left">
        <router-link to="/spaces" class="logo">
          <el-icon :size="22"><Collection /></el-icon>
          <span>企业智能知识库</span>
        </router-link>
        <el-menu mode="horizontal" :default-active="activeMenu" router class="nav-menu">
          <el-menu-item index="/spaces">知识空间</el-menu-item>
          <el-menu-item index="/rag">智能问答</el-menu-item>
        </el-menu>
      </div>
      <div class="header-right">
        <el-input
          v-model="keyword"
          placeholder="搜索文档 / 问题"
          class="search-input"
          :prefix-icon="Search"
          clearable
          @keyup.enter="goSearch"
          @clear="goSearch"
        />
        <el-dropdown @command="onCommand">
          <span class="user-info">
            <el-avatar :size="32" class="avatar">{{ avatarText }}</el-avatar>
            <span class="user-name">{{ store.user?.realName || store.user?.username }}</span>
            <el-tag size="small" type="info">{{ roleText }}</el-tag>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout" :icon="SwitchButton">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>
    <el-main class="main">
      <router-view v-slot="{ Component, route: r }">
        <transition name="fade" mode="out-in">
          <!-- 关键：用 route.fullPath 做 key，强制每次路径变化都完全重新 mount -->
          <component :is="Component" :key="r.fullPath" />
        </transition>
      </router-view>
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Collection, Search, SwitchButton } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {ElMessage, ElMessageBox} from "element-plus";

const route = useRoute()
const router = useRouter()
const store = useUserStore()
store.restoreUser()

const keyword = ref('')
const activeMenu = computed(() => {
  if (route.path.startsWith('/rag')) return '/rag'
  return '/spaces'
})
const avatarText = computed(() => (store.user?.realName || store.user?.username || '?').charAt(0).toUpperCase())
const roleText = computed(() => {
  const r = store.user?.role
  if (r === 'ADMIN') return '管理员'
  if (r === 'OWNER') return '空间主'
  return '成员'
})

function goSearch() {
  router.push({ path: '/search', query: { keyword: keyword.value || '' } })
}

function onCommand(cmd: string) {
  if (cmd === 'logout') {
    ElMessage.success('退出登录成功')
    ElMessageBox.confirm('确定退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      store.logout()
      router.push('/login')
    })
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 20px;
  height: 60px !important;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 24px;
}
.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: #409eff;
}
.nav-menu {
  border-bottom: none;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}
.search-input {
  width: 300px;
}
.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.avatar {
  background: #409eff;
  color: #fff;
}
.user-name {
  font-size: 14px;
}
.main {
  padding: 0;
  background: #f5f7fa;
  overflow-y: auto;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>

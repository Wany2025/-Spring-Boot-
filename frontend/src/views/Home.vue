<template>
  <div class="app-page home-page">
    <!-- Banner -->
    <div class="home-banner">
      <div class="banner-bg"></div>
      <div class="banner-inner">
        <h1 class="banner-title">企业知识库 · 知识赋能，协同共赢</h1>
        <p class="banner-sub">汇聚企业智慧，快速查找所需，助力高效工作</p>
        <div class="search-box">
          <el-input v-model="keyword" placeholder="请输入关键词，例如：Spring Boot配置、系统架构、开发规范..." :prefix-icon="Search" size="large" @keyup.enter="goSearch">
            <template #append>
              <el-button type="primary" :icon="Search" @click="goSearch">搜索</el-button>
            </template>
          </el-input>
        </div>
        <div class="hot-search">
          <span class="hot-label"><el-icon><Lightning /></el-icon> 热门搜索：</span>
          <span v-for="kw in hotKeywords" :key="kw" class="hot-chip" @click="keyword = kw; goSearch()">{{ kw }}</span>
        </div>
      </div>
    </div>

    <!-- 主内容区 -->
    <el-row :gutter="16" class="home-row">
      <!-- 左侧：热门推荐 / 最新文档 -->
      <el-col :span="18">
        <div class="surface panel">
          <div class="tab-bar">
            <div class="tab-item" :class="{ active: tab === 'hot' }" @click="switchTab('hot')">
              <el-icon class="tab-icon"><Lightning /></el-icon> 热门推荐
            </div>
            <div class="tab-item" :class="{ active: tab === 'latest' }" @click="switchTab('latest')">
              <el-icon class="tab-icon"><Clock /></el-icon> 最新文档
            </div>
            <span class="tab-more muted">查看更多 ›</span>
          </div>

          <div v-loading="loading">
            <div v-if="list.length === 0 && !loading" class="empty">
              <el-empty description="暂无文档" />
            </div>
            <div v-for="d in list" :key="d.id" class="doc-item" @click="openDoc(d.id)">
              <div class="doc-thumb" :style="{ background: thumbBg(d.id) }">
                <el-icon :size="24"><Document /></el-icon>
              </div>
              <div class="doc-body">
                <div class="doc-title">{{ d.title }}</div>
                <div class="doc-desc">{{ d.tags && d.tags.length ? d.tags.join(' · ') : (d.spaceName || '') }}</div>
                <div class="doc-meta">
                  <span><el-icon><FolderOpened /></el-icon> {{ d.spaceName || '未分类' }}</span>
                  <span><el-icon><Clock /></el-icon> {{ fmtTime(d.updateTime) }}</span>
                  <span><el-icon><User /></el-icon> {{ d.creatorName || '未知' }}</span>
                </div>
              </div>
              <div class="doc-stats">
                <span><el-icon><View /></el-icon> {{ d.browseCount || 0 }}</span>
                <span v-if="tab === 'hot'"><el-icon><Star /></el-icon> {{ d.favoriteCount || 0 }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-col>

      <!-- 右侧：知识库分类 -->
      <el-col :span="6">
        <div class="surface panel">
          <div class="panel-head">
            <span class="head-left"><el-icon><FolderOpened /></el-icon> 知识库分类</span>
            <span class="head-more muted">全部分类 ›</span>
          </div>
          <div v-loading="spacesLoading">
            <div v-if="spaces.length === 0 && !spacesLoading" class="muted" style="padding:12px 0">暂无空间</div>
            <div v-for="s in spaces" :key="s.id" class="space-row" @click="openSpace(s.id)">
              <span class="space-icon"><el-icon><FolderOpened /></el-icon></span>
              <span class="space-name">{{ s.name }}</span>
              <span class="space-count">{{ s.docCount || 0 }}</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Lightning, Clock, Document, FolderOpened, User, View, Star } from '@element-plus/icons-vue'
import { documentApi, spaceApi } from '@/api'
import type { DocVO, SpaceVO } from '@/api/types'

const router = useRouter()
const keyword = ref('')
const tab = ref<'hot' | 'latest'>('hot')
const list = ref<DocVO[]>([])
const loading = ref(false)
const spaces = ref<SpaceVO[]>([])
const spacesLoading = ref(false)

const hotKeywords = ['Spring Boot', '微服务架构', '数据库优化', '开发规范', '项目部署']

function thumbBg(id: number) {
  const colors = ['#e8f0fe', '#f3ecfb', '#e6f6ee', '#fdeee3', '#e0f2f1']
  return colors[id % colors.length]
}

function fmtTime(t?: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}

async function loadList() {
  loading.value = true
  try {
    if (tab.value === 'hot') {
      list.value = await documentApi.hot(6)
    } else {
      list.value = await documentApi.recent()
    }
  } finally {
    loading.value = false
  }
}

async function switchTab(t: 'hot' | 'latest') {
  if (tab.value === t) return
  tab.value = t
  await loadList()
}

async function loadSpaces() {
  spacesLoading.value = true
  try {
    spaces.value = await spaceApi.list()
  } finally {
    spacesLoading.value = false
  }
}

function goSearch() {
  if (!keyword.value.trim()) return
  router.push(`/search?q=${encodeURIComponent(keyword.value.trim())}`)
}

function openDoc(id: number) {
  router.push(`/documents/${id}`)
}

function openSpace(id: number) {
  router.push(`/spaces/${id}`)
}

onMounted(() => {
  loadList()
  loadSpaces()
})
</script>

<style scoped>
.home-page { padding-bottom: var(--space-10); }

/* Banner */
.home-banner { position: relative; overflow: hidden; border-radius: var(--kb-radius); margin-bottom: var(--space-5); }
.banner-bg {
  height: 260px;
  background:
    linear-gradient(90deg, rgba(15,30,80,0.55) 0%, rgba(15,30,80,0.25) 45%, transparent 75%),
    url('/images/home-banner.png') center/cover no-repeat;
}
.banner-inner {
  position: absolute; inset: 0;
  display: flex; flex-direction: column; justify-content: center;
  padding: 0 var(--space-8);
}
.banner-title { margin: 0 0 var(--space-2); font-size: 32px; color: #fff; font-weight: 700; }
.banner-sub { margin: 0 0 var(--space-5); color: rgba(255,255,255,0.85); font-size: var(--type-subtitle); }
.search-box { max-width: 640px; margin-bottom: var(--space-3); }
.hot-search { display: flex; align-items: center; gap: var(--space-2); flex-wrap: wrap; }
.hot-label { color: rgba(255,255,255,0.9); font-size: var(--type-caption); display: flex; align-items: center; gap: 4px; }
.hot-chip {
  background: rgba(255,255,255,0.18); color: #fff;
  padding: 4px 12px; border-radius: 16px; font-size: var(--type-caption); cursor: pointer;
}
.hot-chip:hover { background: rgba(255,255,255,0.3); }

/* 主内容 */
.panel { border-radius: var(--kb-radius); padding: var(--space-4); }
.tab-bar { display: flex; align-items: center; gap: var(--space-5); border-bottom: 1px solid var(--kb-border); padding-bottom: var(--space-3); margin-bottom: var(--space-2); }
.tab-item { display: flex; align-items: center; gap: 6px; cursor: pointer; font-size: var(--type-subtitle); color: var(--kb-muted); padding-bottom: var(--space-2); border-bottom: 2px solid transparent; }
.tab-item.active { color: var(--kb-primary); border-bottom-color: var(--kb-primary); font-weight: 600; }
.tab-icon { color: #e0a939; }
.tab-more { margin-left: auto; font-size: var(--type-caption); cursor: pointer; }

/* 文档列表 */
.doc-item { display: flex; align-items: center; gap: var(--space-3); padding: var(--space-3) 0; border-bottom: 1px solid var(--kb-border); cursor: pointer; }
.doc-item:last-child { border-bottom: none; }
.doc-thumb { width: 56px; height: 56px; border-radius: 8px; display: flex; align-items: center; justify-content: center; color: var(--kb-primary); flex-shrink: 0; }
.doc-body { flex: 1; min-width: 0; }
.doc-title { font-size: var(--type-subtitle); color: var(--kb-ink); font-weight: 600; }
.doc-desc { font-size: var(--type-caption); color: var(--kb-muted); margin-top: 2px; }
.doc-meta { display: flex; gap: var(--space-3); font-size: 12px; color: var(--kb-muted); margin-top: 6px; }
.doc-meta span { display: flex; align-items: center; gap: 3px; }
.doc-stats { display: flex; gap: var(--space-3); font-size: 12px; color: var(--kb-muted); flex-shrink: 0; }
.doc-stats span { display: flex; align-items: center; gap: 3px; }

/* 空间分类 */
.panel-head { display: flex; justify-content: space-between; align-items: center; font-weight: 600; color: var(--kb-ink); font-size: var(--type-subtitle); margin-bottom: var(--space-3); }
.head-left { display: flex; align-items: center; gap: 6px; color: var(--kb-primary); }
.head-more { font-size: var(--type-caption); cursor: pointer; }
.space-row { display: flex; align-items: center; gap: var(--space-2); padding: 8px 0; cursor: pointer; }
.space-row:hover { color: var(--kb-primary); }
.space-icon { color: var(--kb-primary); }
.space-name { flex: 1; font-size: var(--type-label); color: var(--kb-ink); }
.space-count { background: var(--kb-primary-soft); color: var(--kb-primary); font-size: 11px; padding: 2px 8px; border-radius: 10px; }
.empty { padding: var(--space-8) 0; }
</style>

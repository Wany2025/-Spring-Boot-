<template>
  <div class="app-page">
    <div class="page-head">
      <h2 class="page-title">我的收藏</h2>
      <span class="muted">共 {{ list.length }} 篇收藏文档</span>
    </div>

    <div class="surface panel" v-loading="loading">
      <div v-if="list.length === 0 && !loading" class="empty">
        <el-empty description="还没有收藏任何文档，去文档详情页点击收藏吧" />
      </div>
      <div v-for="f in list" :key="f.docId" class="fav-row" @click="openDoc(f.docId)">
        <span class="fav-icon"><el-icon><Document /></el-icon></span>
        <div class="fav-body">
          <div class="fav-name">{{ f.docTitle }}</div>
          <div class="fav-date">收藏于 {{ f.createTime }}</div>
        </div>
        <el-button link type="danger" :icon="StarFilled" @click.stop="onRemove(f.docId)">取消收藏</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Document, StarFilled } from '@element-plus/icons-vue'
import { profileApi } from '@/api'
import type { FavoriteVO } from '@/api/types'

const router = useRouter()
const list = ref<FavoriteVO[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = await profileApi.favorites()
  } finally {
    loading.value = false
  }
}

function openDoc(id: number) {
  router.push(`/documents/${id}`)
}

async function onRemove(docId: number) {
  try {
    await profileApi.toggleFavorite(docId)
    ElMessage.success('已取消收藏')
    load()
  } catch {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
.page-head { display: flex; align-items: baseline; gap: var(--space-3); margin-bottom: var(--space-4); }
.page-title { margin: 0; font-size: var(--type-headline); color: var(--kb-ink); }
.panel { border-radius: var(--kb-radius); padding: var(--space-2) var(--space-4); }
.empty { padding: var(--space-8) 0; }
.fav-row {
  display: flex; align-items: center; gap: var(--space-3);
  padding: var(--space-3) 0; border-bottom: 1px solid var(--kb-border); cursor: pointer;
}
.fav-row:last-child { border-bottom: none; }
.fav-icon {
  width: 36px; height: 36px; border-radius: 8px;
  background: var(--kb-primary-soft); color: var(--kb-primary);
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.fav-body { flex: 1; min-width: 0; }
.fav-name { font-size: var(--type-subtitle); color: var(--kb-ink); }
.fav-date { font-size: var(--type-caption); color: var(--kb-muted); margin-top: 2px; }
</style>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="search-bar">
        <el-input
          v-model="keyword"
          placeholder="输入关键词搜索（支持全文 + 语义混合检索）"
          size="large"
          :prefix-icon="Search"
          clearable
          @keyup.enter="doSearch"
          @clear="doSearch"
        >
          <template #append>
            <el-button @click="doSearch">搜索</el-button>
          </template>
        </el-input>
        <el-select v-model="spaceId" placeholder="全部空间" clearable style="width: 200px; margin-left: 12px">
          <el-option v-for="s in spaces" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
      </div>
    </el-card>

    <el-card shadow="never" style="margin-top: 12px" v-loading="loading">
      <div v-if="keyword" class="result-tip">
        共找到 <b>{{ total }}</b> 条与「{{ keyword }}」相关的文档
      </div>
      <el-empty v-if="!loading && keyword && hits.length === 0" description="没有找到相关文档，换个关键词试试" />
      <el-empty v-if="!keyword" description="请输入关键词开始搜索" />

      <div v-for="hit in hits" :key="hit.docId" class="hit-item" @click="open(hit.docId)">
        <div class="hit-title">
          <el-link type="primary">{{ hit.title }}</el-link>
          <el-tag size="small" type="success">相关度 {{ (hit.score * 100).toFixed(0) }}%</el-tag>
        </div>
        <div class="hit-snippet" v-html="hit.snippet"></div>
        <div class="hit-meta">更新于 {{ hit.updateTime }}</div>
      </div>

      <el-pagination
        v-if="total > 0"
        class="pager"
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="doSearch"
        @size-change="doSearch"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { searchApi, spaceApi } from '@/api'
import type { SearchHitVO, SpaceVO } from '@/api/types'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const spaceId = ref<number | undefined>()
const spaces = ref<SpaceVO[]>([])
const hits = ref<SearchHitVO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

async function doSearch() {
  if (!keyword.value.trim()) {
    hits.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const res = await searchApi.search({ keyword: keyword.value.trim(), spaceId: spaceId.value, page: page.value, size: size.value })
    hits.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function open(id: number) {
  router.push(`/documents/${id}`)
}

onMounted(async () => {
  spaces.value = await spaceApi.list()
  keyword.value = (route.query.keyword as string) || ''
  if (keyword.value) doSearch()
})

watch(() => route.query.keyword, (kw) => {
  keyword.value = (kw as string) || ''
  page.value = 1
  doSearch()
})
</script>

<style scoped>
.search-bar { display: flex; align-items: center; }
.result-tip { color: #606266; margin-bottom: 12px; }
.hit-item { padding: 14px 0; border-bottom: 1px solid #f0f2f5; cursor: pointer; }
.hit-item:hover { background: #fafbfc; }
.hit-title { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; font-size: 16px; }
.hit-snippet { color: #303133; font-size: 14px; line-height: 1.7; }
.hit-meta { color: #909399; font-size: 12px; margin-top: 6px; }
.pager { margin-top: 16px; justify-content: flex-end; display: flex; }
</style>

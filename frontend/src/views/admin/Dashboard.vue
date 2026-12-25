<template>
  <div class="app-page admin-dash">
    <!-- 顶部统计卡片 -->
    <el-row :gutter="16" v-loading="loading">
      <el-col :span="4" v-for="c in cards" :key="c.label">
        <div class="stat-card">
          <div class="stat-icon" :style="{ background: c.bg, color: c.color }">
            <el-icon :size="22"><component :is="c.icon" /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-value">{{ c.value }}</div>
            <div class="stat-label">{{ c.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="row-charts">
      <el-col :span="14">
        <div class="surface panel">
          <div class="panel-head">
            <span><el-icon><TrendCharts /></el-icon> 近 7 天新增文档</span>
          </div>
          <div ref="trendRef" class="chart-box"></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="surface panel">
          <div class="panel-head">
            <span><el-icon><Cloudy /></el-icon> 热门关键词云</span>
          </div>
          <div ref="wordRef" class="chart-box"></div>
        </div>
      </el-col>
    </el-row>

    <div class="surface panel tip" v-if="data?.failedIndexDocs">
      <el-alert type="warning" :closable="false">
        当前有 {{ data.failedIndexDocs }} 篇文档索引失败，建议到「文档详情」触发重新索引。
      </el-alert>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { adminApi } from '@/api'
import type { AdminDashboardVO } from '@/api/types'
import { User, FolderOpened, Document, View, TrendCharts, Cloudy, Plus } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import 'echarts-wordcloud'

const loading = ref(false)
const data = ref<AdminDashboardVO | null>(null)

const trendRef = ref<HTMLElement | null>(null)
const wordRef = ref<HTMLElement | null>(null)
let trendChart: echarts.ECharts | null = null
let wordChart: echarts.ECharts | null = null

const cards = computed(() => [
  { label: '用户总数', value: data.value?.userCount ?? 0, icon: User, color: '#3b6cff', bg: '#e8f0fe' },
  { label: '空间总数', value: data.value?.spaceCount ?? 0, icon: FolderOpened, color: '#e0a939', bg: '#fdf3e0' },
  { label: '文档总数', value: data.value?.docCount ?? 0, icon: Document, color: '#22a06b', bg: '#e6f6ee' },
  { label: '总浏览量', value: data.value?.totalBrowseCount ?? 0, icon: View, color: '#a259ff', bg: '#f1e9ff' },
  { label: '近7天新增', value: data.value?.newDocs7d ?? 0, icon: Plus, color: '#ff6b8a', bg: '#ffe9ef' }
])

async function load() {
  loading.value = true
  try {
    data.value = await adminApi.dashboard()
    await nextTick()
    renderTrend()
    renderWordCloud()
  } finally {
    loading.value = false
  }
}

function renderTrend() {
  if (!trendRef.value || !data.value) return
  trendChart?.dispose()
  trendChart = echarts.init(trendRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 30, right: 20, top: 20, bottom: 30 },
    xAxis: {
      type: 'category',
      data: data.value.docTrend7d.map((p) => p.date),
      axisLine: { lineStyle: { color: '#ddd' } }
    },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f0f0' } } },
    series: [{
      data: data.value.docTrend7d.map((p) => p.count),
      type: 'line',
      smooth: true,
      areaStyle: { opacity: 0.15 },
      lineStyle: { color: '#3b6cff' },
      itemStyle: { color: '#3b6cff' }
    }]
  })
}

function renderWordCloud() {
  if (!wordRef.value || !data.value) return
  wordChart?.dispose()
  wordChart = echarts.init(wordRef.value)
  wordChart.setOption({
    tooltip: { show: true },
    series: [{
      type: 'wordCloud',
      shape: 'circle',
      sizeRange: [12, 36],
      rotationRange: [-30, 30],
      gridSize: 6,
      textStyle: {
        color: () => `hsl(${Math.floor(Math.random() * 360)}, 65%, 50%)`
      },
      emphasis: { textStyle: { fontWeight: 'bold' } },
      data: data.value.hotWords
    }]
  })
}

function onResize() {
  trendChart?.resize()
  wordChart?.resize()
}

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  trendChart?.dispose()
  wordChart?.dispose()
})
</script>

<style scoped>
.admin-dash { padding-bottom: var(--space-6); }
.stat-card {
  background: var(--kb-surface); border-radius: var(--kb-radius);
  padding: var(--space-4); display: flex; align-items: center; gap: var(--space-3);
  border: 1px solid var(--kb-border);
}
.stat-icon {
  width: 44px; height: 44px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.stat-value { font-size: 24px; font-weight: 700; color: var(--kb-ink); line-height: 1.1; }
.stat-label { font-size: var(--type-caption); color: var(--kb-muted); margin-top: 4px; }
.row-charts { margin-top: var(--space-5); }
.panel { border-radius: var(--kb-radius); padding: var(--space-4); }
.panel-head { font-weight: 600; color: var(--kb-ink); margin-bottom: var(--space-3); display: flex; align-items: center; gap: 6px; }
.chart-box { height: 320px; }
.tip { margin-top: var(--space-4); }
</style>

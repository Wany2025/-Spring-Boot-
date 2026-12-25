<template>
  <div class="app-page admin-dash" v-loading="loading">
    <!-- ===== 顶部页头 ===== -->
    <div class="dash-header">
      <div>
        <h2 class="dash-title">数据总览</h2>
        <p class="dash-subtitle">实时掌握企业知识库运行健康度与核心指标</p>
      </div>
      <div class="dash-meta">
        <span class="meta-item">
          <span class="dot ok"></span>
          系统运行正常
        </span>
        <span class="meta-divider"></span>
        <span class="meta-item muted">数据更新于 {{ now }}</span>
      </div>
    </div>

    <!-- ===== 指标卡片行（6 张） ===== -->
    <el-row :gutter="16">
      <el-col :span="4" v-for="(c, i) in metricCards" :key="c.label">
        <div class="stat-card" :style="{ '--accent': c.color, '--bg-soft': c.bg, '--delay': i * 60 + 'ms' }">
          <div class="stat-top">
            <div class="stat-icon">
              <el-icon :size="20"><component :is="c.icon" /></el-icon>
            </div>
            <transition name="fade">
              <span v-if="c.trend" class="stat-trend" :class="c.trendUp ? 'up' : 'down'">
                <el-icon :size="11"><component :is="c.trendUp ? CaretTop : CaretBottom" /></el-icon>
                {{ c.trend }}
              </span>
            </transition>
          </div>
          <div class="stat-value">{{ c.value }}</div>
          <div class="stat-label">{{ c.label }}</div>
          <div class="stat-bar"></div>
        </div>
      </el-col>
    </el-row>

    <!-- ===== 组件健康状态长条 ===== -->
    <div class="health-strip" :style="{ '--delay': '360ms' }">
      <div class="health-strip-head">
        <div class="panel-title-wrap">
          <span class="panel-title-bar"></span>
          <span class="panel-title"><el-icon><Platform /></el-icon> 组件运行状态</span>
        </div>
        <span class="panel-more">{{ data?.esOk && data?.minioOk ? '全部正常' : '存在异常' }}</span>
      </div>
      <div class="health-strip-body">
        <div class="health-unit">
          <span class="pulse-dot" :class="{ bad: !data?.esOk }"></span>
          <div class="health-unit-info">
            <div class="health-unit-name">Elasticsearch</div>
            <div class="health-unit-desc">全文检索引擎 · 文档索引</div>
          </div>
          <span class="health-unit-badge" :class="data?.esOk ? 'ok' : 'bad'">{{ data?.esOk ? '运行中' : '异常' }}</span>
        </div>
        <span class="health-divider"></span>
        <div class="health-unit">
          <span class="pulse-dot" :class="{ bad: !data?.minioOk }"></span>
          <div class="health-unit-info">
            <div class="health-unit-name">MinIO</div>
            <div class="health-unit-desc">对象存储 · 附件与文件</div>
          </div>
          <span class="health-unit-badge" :class="data?.minioOk ? 'ok' : 'bad'">{{ data?.minioOk ? '运行中' : '异常' }}</span>
        </div>
      </div>
    </div>

    <!-- ===== 趋势图 + 部门人数饼图 ===== -->
    <el-row :gutter="16" class="row-charts">
      <el-col :span="14">
        <div class="panel surface">
          <div class="panel-head">
            <div class="panel-title-wrap">
              <span class="panel-title-bar"></span>
              <span class="panel-title"><el-icon><TrendCharts /></el-icon> 近 7 天趋势</span>
            </div>
            <el-radio-group v-model="trendMetric" size="small">
              <el-radio-button value="aiSearch">AI 搜索</el-radio-button>
              <el-radio-button value="browse">浏览</el-radio-button>
              <el-radio-button value="download">下载</el-radio-button>
            </el-radio-group>
          </div>
          <div ref="trendRef" class="chart-box"></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="panel surface">
          <div class="panel-head">
            <div class="panel-title-wrap">
              <span class="panel-title-bar"></span>
              <span class="panel-title"><el-icon><PieChart /></el-icon> 部门人数占比</span>
            </div>
            <span class="panel-more">共 {{ data?.userCount ?? 0 }} 人</span>
          </div>
          <div ref="pieRef" class="chart-box"></div>
        </div>
      </el-col>
    </el-row>

    <!-- ===== 文档贡献排行（横向柱状图） ===== -->
    <el-row :gutter="16" class="row-charts">
      <el-col :span="24">
        <div class="panel surface">
          <div class="panel-head">
            <div class="panel-title-wrap">
              <span class="panel-title-bar"></span>
              <span class="panel-title"><el-icon><Trophy /></el-icon> 文档贡献排行</span>
            </div>
            <span class="panel-more">TOP 5</span>
          </div>
          <div ref="barRef" class="bar-chart-box"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import {
  Document, User, View, Download, MagicStick, Cpu, Platform,
  TrendCharts, Trophy, PieChart, CaretTop, CaretBottom
} from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { adminApi } from '@/api'
import type { AdminDashboardVO } from '@/api/types'

/* =========================================================
 * 真实数据
 * ======================================================= */
const loading = ref(false)
const data = ref<AdminDashboardVO | null>(null)

/* =========================================================
 * 顶部页头时间
 * ======================================================= */
const now = new Date().toLocaleString('zh-CN', { hour12: false })

/* =========================================================
 * 顶部指标卡片
 * ======================================================= */
function formatStorage(bytes: number): string {
  if (!bytes || bytes <= 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let size = bytes
  let unitIndex = 0
  while (size >= 1024 && unitIndex < units.length - 1) {
    size /= 1024
    unitIndex++
  }
  return `${size.toFixed(unitIndex === 0 ? 0 : 1)} ${units[unitIndex]}`
}

const metricCards = computed(() => [
  {
    label: '文档总数', value: (data.value?.docCount ?? 0).toLocaleString(), icon: Document,
    color: '#22a06b', bg: '#e6f6ee', trend: `+${data.value?.newDocs7d ?? 0}`, trendUp: true
  },
  {
    label: '用户总数', value: (data.value?.userCount ?? 0).toLocaleString(), icon: User,
    color: '#3b6cff', bg: '#e8f0fe', trend: '', trendUp: true
  },
  {
    label: 'AI 智能搜索', value: (data.value?.aiSearchCount ?? 0).toLocaleString(), icon: MagicStick,
    color: '#a259ff', bg: '#f1e9ff', trend: '', trendUp: true
  },
  {
    label: '总浏览量', value: (data.value?.totalBrowseCount ?? 0).toLocaleString(), icon: View,
    color: '#e0a939', bg: '#fdf3e0', trend: '', trendUp: true
  },
  {
    label: '文档下载次数', value: (data.value?.totalDownloadCount ?? 0).toLocaleString(), icon: Download,
    color: '#ff6b8a', bg: '#ffe9ef', trend: '', trendUp: true
  },
  {
    label: '存储容量', value: formatStorage(data.value?.storageUsedBytes ?? 0), icon: Cpu,
    color: '#0aa2c0', bg: '#e0f7fb', trend: '', trendUp: true
  }
])

/* =========================================================
 * 趋势图 + 部门饼图 + 贡献排行
 * ======================================================= */
const trendMetric = ref<'aiSearch' | 'browse' | 'download'>('aiSearch')
const trendRef = ref<HTMLElement | null>(null)
const pieRef = ref<HTMLElement | null>(null)
const barRef = ref<HTMLElement | null>(null)
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null
let barChart: echarts.ECharts | null = null

const deptColors = ['#3b6cff', '#e0a939', '#a259ff', '#22a06b', '#ff6b8a', '#0aa2c0', '#6d8eaa']

function getTrendData(): { name: string; color: string; dates: string[]; counts: number[] } {
  const d = data.value
  if (trendMetric.value === 'aiSearch') {
    return {
      name: 'AI 搜索次数', color: '#a259ff',
      dates: d?.aiSearchTrend7d.map(p => p.date) ?? [],
      counts: d?.aiSearchTrend7d.map(p => p.count) ?? []
    }
  } else if (trendMetric.value === 'browse') {
    return {
      name: '浏览量', color: '#e0a939',
      dates: d?.browseTrend7d.map(p => p.date) ?? [],
      counts: d?.browseTrend7d.map(p => p.count) ?? []
    }
  } else {
    return {
      name: '下载次数', color: '#ff6b8a',
      dates: d?.downloadTrend7d.map(p => p.date) ?? [],
      counts: d?.downloadTrend7d.map(p => p.count) ?? []
    }
  }
}

function renderTrend() {
  if (!trendRef.value) return
  trendChart?.dispose()
  trendChart = echarts.init(trendRef.value)
  const s = getTrendData()
  trendChart.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,0.96)',
      borderColor: '#e3e8ed',
      textStyle: { color: '#18222c', fontSize: 12 }
    },
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    xAxis: {
      type: 'category',
      data: s.dates,
      axisLine: { lineStyle: { color: '#e3e8ed' } },
      axisTick: { show: false },
      axisLabel: { color: '#6b7885' }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#f0f3f6', type: 'dashed' } },
      axisLabel: { color: '#6b7885' }
    },
    series: [{
      name: s.name,
      data: s.counts,
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      showSymbol: false,
      lineStyle: { width: 2.5, color: s.color },
      itemStyle: { color: s.color, borderColor: '#fff', borderWidth: 2 },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: s.color + '33' },
            { offset: 1, color: s.color + '05' }
          ]
        }
      },
      animationDuration: 1200,
      animationEasing: 'cubicOut'
    }]
  })
}

function renderPie() {
  if (!pieRef.value) return
  pieChart?.dispose()
  pieChart = echarts.init(pieRef.value)
  const deptData = data.value?.deptDistribution ?? []
  pieChart.setOption({
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(255,255,255,0.96)',
      borderColor: '#e3e8ed',
      textStyle: { color: '#18222c', fontSize: 12 },
      formatter: '{b}<br/>{c} 人 ({d}%)'
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 14,
      textStyle: { color: '#33404d', fontSize: 12 },
      formatter: (name: string) => {
        const item = deptData.find(d => d.name === name)
        if (!item) return name
        const total = deptData.reduce((s, d) => s + d.value, 0)
        const pct = total > 0 ? ((item.value / total) * 100).toFixed(1) : '0'
        return `${name}  ${item.value}人 · ${pct}%`
      }
    },
    series: [{
      name: '部门人数',
      type: 'pie',
      radius: ['55%', '78%'],
      center: ['32%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: {
        borderRadius: 6,
        borderColor: '#fff',
        borderWidth: 2
      },
      label: { show: false },
      emphasis: {
        label: { show: false },
        itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.15)' }
      },
      data: deptData.map((d, i) => ({
        name: d.name, value: d.value,
        itemStyle: { color: deptColors[i % deptColors.length] }
      })),
      animationDuration: 1200,
      animationEasing: 'cubicOut',
      animationDelay: (idx: number) => idx * 150
    }]
  })
}

function renderBar() {
  if (!barRef.value) return
  barChart?.dispose()
  barChart = echarts.init(barRef.value)
  const ranking = data.value?.contribRanking ?? []
  const sorted = [...ranking].sort((a, b) => a.count - b.count)
  const maxCount = Math.max(...ranking.map(r => r.count), 1)

  barChart.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(255,255,255,0.96)',
      borderColor: '#e3e8ed',
      textStyle: { color: '#18222c', fontSize: 12 },
      formatter: (params: any) => {
        const p = Array.isArray(params) ? params[0] : params
        const item = sorted[p.dataIndex]
        return `${item.name}（${item.dept}）<br/>贡献 <b>${item.count}</b> 篇`
      }
    },
    grid: { left: 20, right: 50, top: 10, bottom: 10, containLabel: true },
    xAxis: {
      type: 'value',
      max: maxCount * 1.15,
      axisLabel: { show: false },
      axisLine: { show: false },
      axisTick: { show: false },
      splitLine: { show: false }
    },
    yAxis: {
      type: 'category',
      data: sorted.map(r => r.name),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        color: '#33404d',
        fontSize: 13,
        fontWeight: 600,
        formatter: (name: string) => {
          const item = sorted.find(r => r.name === name)!
          return `{rank|${sorted.indexOf(item) + 1}}  ${name}  {dept|${item.dept}}`
        },
        rich: {
          rank: {
            width: 20, height: 20, borderRadius: 6,
            backgroundColor: '#f0f3f6', color: '#6b7885',
            fontSize: 11, fontWeight: 700, align: 'center'
          },
          dept: {
            color: '#8a96a2', fontSize: 11, fontWeight: 400, padding: [0, 0, 0, 6]
          }
        }
      }
    },
    series: [{
      name: '贡献数',
      type: 'bar',
      data: sorted.map((r, i) => ({
        value: r.count,
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: {
            type: 'linear', x: 0, y: 0, x2: 1, y2: 0,
            colorStops: [
              { offset: 0, color: deptColors[i % deptColors.length] + '88' },
              { offset: 1, color: deptColors[i % deptColors.length] }
            ]
          }
        }
      })),
      barWidth: 16,
      label: {
        show: true,
        position: 'right',
        color: '#18222c',
        fontSize: 13,
        fontWeight: 700,
        formatter: '{c} 篇'
      },
      showBackground: true,
      backgroundStyle: {
        color: '#f5f7f9',
        borderRadius: [0, 6, 6, 0]
      },
      animationDuration: 1200,
      animationEasing: 'cubicOut',
      animationDelay: (idx: number) => idx * 120
    }]
  })
}

function onResize() {
  trendChart?.resize()
  pieChart?.resize()
  barChart?.resize()
}

async function load() {
  loading.value = true
  try {
    data.value = await adminApi.dashboard()
    await nextTick()
    renderTrend()
    renderPie()
    renderBar()
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await load()
  watch(trendMetric, () => renderTrend())
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  trendChart?.dispose()
  pieChart?.dispose()
  barChart?.dispose()
})
</script>

<style scoped>
.admin-dash {
  padding-bottom: var(--space-6);
  /* 局部 token */
  --dash-shadow-sm: 0 1px 2px rgba(24, 34, 44, 0.04);
  --dash-shadow-md: 0 4px 16px rgba(24, 34, 44, 0.06);
  --dash-shadow-hover: 0 8px 24px rgba(24, 34, 44, 0.1);
}

/* ===== 页头 ===== */
.dash-header {
  display: flex; align-items: flex-end; justify-content: space-between;
  margin-bottom: var(--space-5);
}
.dash-title {
  font-size: var(--type-headline); font-weight: 700;
  color: var(--kb-ink); margin: 0;
  letter-spacing: -0.01em;
}
.dash-subtitle {
  font-size: var(--type-label); color: var(--kb-muted);
  margin: 4px 0 0;
}
.dash-meta {
  display: flex; align-items: center; gap: 10px;
  font-size: var(--type-caption); color: var(--kb-text);
}
.meta-item { display: flex; align-items: center; gap: 6px; font-weight: 500; }
.meta-item.muted { color: var(--kb-muted); font-weight: 400; }
.meta-divider { width: 1px; height: 14px; background: var(--kb-border); }
.dot { width: 8px; height: 8px; border-radius: 50%; }
.dot.ok { background: var(--kb-success); box-shadow: 0 0 0 3px rgba(47, 125, 91, 0.15); }

/* ===== 指标卡片 ===== */
.stat-card {
  position: relative; overflow: hidden;
  background: var(--kb-surface);
  border-radius: 12px;
  padding: var(--space-4);
  border: 1px solid var(--kb-border-light);
  box-shadow: var(--dash-shadow-sm);
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  animation: cardIn 0.5s ease both;
  animation-delay: var(--delay, 0ms);
}
.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--dash-shadow-hover);
  border-color: color-mix(in srgb, var(--accent) 30%, var(--kb-border-light));
}
@keyframes cardIn {
  from { opacity: 0; transform: translateY(8px); }
  to   { opacity: 1; transform: translateY(0); }
}

.stat-top {
  display: flex; align-items: flex-start; justify-content: space-between;
  margin-bottom: var(--space-3);
}
.stat-icon {
  width: 38px; height: 38px; border-radius: 10px;
  background: var(--bg-soft); color: var(--accent);
  display: flex; align-items: center; justify-content: center;
  transition: transform 0.25s ease;
}
.stat-card:hover .stat-icon { transform: scale(1.06); }

.stat-value {
  font-size: 26px; font-weight: 700; color: var(--kb-ink);
  line-height: 1.1; letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
  animation: valueIn 0.6s ease both;
}
@keyframes valueIn {
  from { opacity: 0; transform: translateY(6px); }
  to   { opacity: 1; transform: translateY(0); }
}
.stat-label {
  font-size: var(--type-caption); color: var(--kb-muted);
  margin-top: 6px; font-weight: 500;
}
.stat-bar {
  position: absolute; left: 0; bottom: 0;
  height: 2px; width: 0;
  background: linear-gradient(90deg, var(--accent), transparent);
  transition: width 0.4s ease;
}
.stat-card:hover .stat-bar { width: 100%; }

.stat-trend {
  font-size: 11px; font-weight: 600;
  padding: 3px 8px; border-radius: 999px;
  display: inline-flex; align-items: center; gap: 2px;
}
.stat-trend.up { color: var(--kb-success); background: rgba(47, 125, 91, 0.08); }
.stat-trend.down { color: var(--kb-danger); background: rgba(181, 69, 63, 0.08); }

.fade-enter-active { transition: opacity 0.2s ease; }
.fade-enter-from { opacity: 0; }

/* ===== 组件健康长条 ===== */
.health-strip {
  margin-top: var(--space-4);
  background: var(--kb-surface);
  border-radius: 12px;
  border: 1px solid var(--kb-border-light);
  box-shadow: var(--dash-shadow-sm);
  padding: var(--space-4) var(--space-5);
  animation: cardIn 0.5s ease both;
  animation-delay: var(--delay, 0ms);
}
.health-strip-head {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: var(--space-3);
}
.health-strip-body {
  display: flex; align-items: center; gap: var(--space-5);
}
.health-unit {
  flex: 1; display: flex; align-items: center; gap: var(--space-3);
}
.health-unit-info { flex: 1; min-width: 0; }
.health-unit-name {
  font-size: var(--type-subtitle); font-weight: 600; color: var(--kb-ink);
}
.health-unit-desc {
  font-size: var(--type-caption); color: var(--kb-muted); margin-top: 2px;
}
.health-unit-badge {
  font-size: var(--type-caption); font-weight: 600;
  padding: 4px 12px; border-radius: 999px;
}
.health-unit-badge.ok { color: var(--kb-success); background: rgba(47, 125, 91, 0.08); }
.health-unit-badge.bad { color: var(--kb-danger); background: rgba(181, 69, 63, 0.08); }
.health-divider {
  width: 1px; height: 36px; background: var(--kb-border);
}
.pulse-dot {
  width: 8px; height: 8px; border-radius: 50%;
  background: var(--kb-success);
  position: relative;
}
.pulse-dot::after {
  content: ''; position: absolute; inset: -3px;
  border-radius: 50%; border: 1px solid var(--kb-success);
  opacity: 0.5; animation: pulse 2s ease-out infinite;
}
.pulse-dot.bad { background: var(--kb-danger); }
.pulse-dot.bad::after { border-color: var(--kb-danger); }
@keyframes pulse {
  0%   { transform: scale(0.8); opacity: 0.6; }
  100% { transform: scale(1.8); opacity: 0; }
}

/* ===== 面板 ===== */
.row-charts { margin-top: var(--space-5); }
.panel {
  border-radius: 12px; padding: var(--space-4);
  border: 1px solid var(--kb-border-light);
  box-shadow: var(--dash-shadow-sm);
}
.panel-head {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: var(--space-3);
}
.panel-title-wrap { display: flex; align-items: center; gap: 10px; }
.panel-title-bar {
  width: 3px; height: 14px; border-radius: 2px;
  background: linear-gradient(180deg, var(--kb-primary), var(--kb-primary-light-3));
}
.panel-title {
  font-size: var(--type-subtitle); font-weight: 600; color: var(--kb-ink);
  display: flex; align-items: center; gap: 6px;
}
.panel-more {
  font-size: 11px; color: var(--kb-muted);
  padding: 2px 8px; background: var(--kb-surface-alt);
  border-radius: 999px; letter-spacing: 0.05em;
}
.chart-box { height: 300px; }

/* ===== 贡献排行（横向柱状图） ===== */
.bar-chart-box { height: 260px; }
</style>

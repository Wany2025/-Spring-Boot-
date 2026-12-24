<template>
  <div class="app-page profile-page">
    <!-- 顶部 Banner -->
    <div class="profile-banner surface">
      <div class="banner-bg"></div>
      <div class="banner-inner">
        <div class="banner-avatar">
          <el-avatar :size="72" class="big-avatar">{{ avatarText }}</el-avatar>
        </div>
        <div class="banner-info">
          <div class="banner-name-row">
            <h2 class="banner-name">{{ user?.realName || user?.username }}</h2>
            <el-tag size="small" effect="dark" class="banner-tag">{{ roleText }}</el-tag>
          </div>
          <div class="banner-meta">
            <span>{{ user?.email || '未设置邮箱' }}</span>
          </div>
          <div class="banner-slogan">
            <el-icon><ChatLineRound /></el-icon>
            持续学习，探索知识的无限可能！
          </div>
        </div>
        <div class="banner-action">
          <el-button class="edit-btn" :icon="EditPen">编辑资料</el-button>
        </div>
      </div>
    </div>

    <!-- 统计卡片行 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="s in stats" :key="s.label">
        <div class="stat-card surface">
          <span class="stat-icon" :style="{ background: s.bg, color: s.color }">
            <el-icon :size="20"><component :is="s.icon" /></el-icon>
          </span>
          <div class="stat-text">
            <div class="stat-value">{{ s.value }}<small> {{ s.unit }}</small></div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <!-- 左列：个人信息 -->
      <el-col :span="7">
        <div class="surface panel">
          <div class="panel-head">个人信息</div>
          <div class="profile-avatar-wrap">
            <el-avatar :size="84" class="mid-avatar">{{ avatarText }}</el-avatar>
          </div>
          <div class="info-list">
            <div class="info-row"><span class="info-key">姓名</span><span class="info-val">{{ user?.realName || '—' }}</span></div>
            <div class="info-row"><span class="info-key">账号</span><span class="info-val">{{ user?.username || '—' }}</span></div>
            <div class="info-row"><span class="info-key">角色</span><span class="info-val">{{ roleText }}</span></div>
            <div class="info-row"><span class="info-key">邮箱</span><span class="info-val">{{ user?.email || '未设置' }}</span></div>
          </div>
          <el-divider />
          <div class="safety">
            <div class="safety-title"><el-icon><Lock /></el-icon> 账号安全</div>
            <div class="safety-level"><el-icon class="ok"><CircleCheckFilled /></el-icon> 安全等级：高</div>
          </div>
          <el-button class="pwd-btn" :icon="Lock" style="width:100%">修改密码</el-button>
        </div>
      </el-col>

      <!-- 右列：动态 + 收藏 -->
      <el-col :span="17">
        <el-row :gutter="16">
          <!-- 最近动态 -->
          <el-col :span="16">
            <div class="surface panel">
              <div class="panel-head">
                <span class="head-left"><el-icon class="flash"><Lightning /></el-icon> 最近动态</span>
                <span class="head-more muted">查看更多 ›</span>
              </div>
              <ul class="feed">
                <li v-for="(f, i) in feeds" :key="i" class="feed-item">
                  <span class="dot"></span>
                  <span class="feed-time">{{ f.time }}</span>
                  <span class="feed-icon" :style="{ color: f.color }"><el-icon><component :is="f.icon" /></el-icon></span>
                  <span class="feed-text">{{ f.text }}</span>
                </li>
              </ul>
            </div>
          </el-col>

          <!-- 我的收藏 -->
          <el-col :span="8">
            <div class="surface panel">
              <div class="panel-head">
                <span class="head-left star"><StarFilled /></span>
                <span class="head-more muted">查看更多 ›</span>
              </div>
              <div class="fav-title">我的收藏</div>
              <div v-for="(f, i) in favs" :key="i" class="fav-item">
                <span class="fav-doc-icon" :style="{ background: f.bg }"><el-icon><Document /></el-icon></span>
                <div class="fav-meta">
                  <div class="fav-name">{{ f.name }}</div>
                  <div class="fav-date">{{ f.date }}</div>
                </div>
                <el-icon class="fav-more"><MoreFilled /></el-icon>
              </div>
            </div>
          </el-col>

          <!-- 贡献统计（占位图表） -->
          <el-col :span="16">
            <div class="surface panel">
              <div class="panel-head">
                <span class="head-left"><el-icon class="chart"><TrendCharts /></el-icon> 贡献统计</span>
                <div class="seg">
                  <span class="seg-item active">近7天</span>
                  <span class="seg-item">近30天</span>
                  <span class="seg-item">近一年</span>
                </div>
              </div>
              <div class="chart-ph">
                <el-icon :size="40" color="var(--kb-primary-light-5)"><TrendCharts /></el-icon>
                <p class="muted">贡献趋势图（待后端提供统计接口后接入）</p>
              </div>
            </div>
          </el-col>

          <!-- 快捷设置 -->
          <el-col :span="8">
            <div class="surface panel">
              <div class="panel-head">
                <span class="head-left"><el-icon class="gear"><Setting /></el-icon> 快捷设置</span>
              </div>
              <div class="quick-grid">
                <div v-for="q in quicks" :key="q.label" class="quick-item">
                  <span class="quick-icon" :style="{ background: q.bg, color: q.color }"><el-icon :size="18"><component :is="q.icon" /></el-icon></span>
                  <span class="quick-label">{{ q.label }}</span>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import {
  EditPen, ChatLineRound, Lock, CircleCheckFilled, Lightning, StarFilled,
  MoreFilled, Document, TrendCharts, Setting, Files, Star, Clock, Plus,
  Bell, View, Operation
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const store = useUserStore()
const user = computed(() => store.user)
const avatarText = computed(() => (user.value?.realName || user.value?.username || '?').charAt(0).toUpperCase())
const roleText = computed(() => {
  const r = user.value?.role
  if (r === 'ADMIN') return '管理员'
  if (r === 'OWNER') return '空间主'
  return '企业员工'
})

const stats = [
  { label: '我的文档', value: 0, unit: '篇', icon: Files, bg: 'var(--kb-primary-soft)', color: 'var(--kb-primary)' },
  { label: '我的收藏', value: 0, unit: '篇', icon: Star, bg: '#f3ecfb', color: '#8b5cf6' },
  { label: '我的足迹', value: 0, unit: '次', icon: Clock, bg: '#e6f6ee', color: '#2f7d5b' },
  { label: '我的贡献', value: 0, unit: '篇', icon: Plus, bg: '#fdeee3', color: '#e07b39' }
]

const feeds = [
  { time: '3小时前', icon: StarFilled, color: '#e0a939', text: '你收藏了文档《Spring Boot 项目最佳实践指南》' },
  { time: '昨天', icon: Document, color: 'var(--kb-primary)', text: '你阅读了文档《Elasticsearch 高级搜索技巧》' },
  { time: '12-18', icon: Plus, color: '#2f7d5b', text: '你贡献了文档《数据库性能优化指南》' },
  { time: '12-17', icon: Setting, color: '#8b5cf6', text: '你搜索了关键词 "微服务架构"' },
  { time: '12-16', icon: Clock, color: 'var(--kb-muted)', text: '你登录了系统' }
]

const favs = [
  { name: 'Spring Boot 项目最佳实践指南', date: '2025-12-20', bg: 'var(--kb-primary-soft)' },
  { name: 'Elasticsearch 高级搜索技巧', date: '2025-12-19', bg: '#e6f6ee' },
  { name: '公司开发规范 v2.0', date: '2025-12-12', bg: '#fdeee3' }
]

const quicks = [
  { label: '修改密码', icon: Lock, bg: 'var(--kb-primary-soft)', color: 'var(--kb-primary)' },
  { label: '消息设置', icon: Bell, bg: '#e6f6ee', color: '#2f7d5b' },
  { label: '隐私设置', icon: View, bg: '#f3ecfb', color: '#8b5cf6' },
  { label: '主题设置', icon: Operation, bg: '#fdeee3', color: '#e07b39' }
]
</script>

<style scoped>
.profile-page { padding-bottom: var(--space-10); }

/* Banner */
.profile-banner {
  position: relative;
  overflow: hidden;
  border-radius: var(--kb-radius);
  margin-bottom: var(--space-5);
}
.banner-bg {
  height: 160px;
  background: linear-gradient(120deg, var(--kb-primary-deep) 0%, var(--kb-primary) 55%, var(--kb-primary-light-3) 100%);
}
.banner-inner {
  display: flex;
  align-items: flex-end;
  gap: var(--space-5);
  padding: 0 var(--space-6) var(--space-5);
  margin-top: -44px;
}
.banner-avatar .big-avatar {
  border: 4px solid var(--kb-surface);
  background: var(--kb-primary);
  color: #fff;
  font-size: 28px;
  font-weight: 600;
  box-shadow: var(--kb-shadow-hover);
}
.banner-info { flex: 1; padding-bottom: 4px; }
.banner-name-row { display: flex; align-items: center; gap: var(--space-3); }
.banner-name { margin: 0; font-size: var(--type-headline); color: var(--kb-ink); }
.banner-tag { background: var(--kb-primary); border: none; }
.banner-meta { color: var(--kb-muted); font-size: var(--type-label); margin-top: 2px; }
.banner-slogan {
  margin-top: var(--space-2);
  color: var(--kb-text);
  font-size: var(--type-label);
  display: flex;
  align-items: center;
  gap: 6px;
}
.banner-action { padding-bottom: 4px; }
.edit-btn { background: rgba(255,255,255,0.16); color: #fff; border: none; }

/* 统计卡片 */
.stat-row { margin-bottom: var(--space-5); }
.stat-card {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-4);
  border-radius: var(--kb-radius);
}
.stat-icon {
  width: 46px; height: 46px;
  border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.stat-value { font-size: 24px; font-weight: 700; color: var(--kb-ink); line-height: 1.1; }
.stat-value small { font-size: var(--type-caption); font-weight: 400; color: var(--kb-muted); }
.stat-label { font-size: var(--type-caption); color: var(--kb-muted); margin-top: 2px; }

/* 通用面板 */
.panel { border-radius: var(--kb-radius); padding: var(--space-4); margin-bottom: var(--space-4); }
.panel-head {
  display: flex; justify-content: space-between; align-items: center;
  font-weight: 600; color: var(--kb-ink); font-size: var(--type-subtitle);
  margin-bottom: var(--space-4);
}
.head-left { display: flex; align-items: center; gap: 6px; }
.head-left.flash, .head-left.chart, .head-left.gear { color: var(--kb-primary); }
.head-more { font-size: var(--type-caption); cursor: pointer; }

/* 个人信息 */
.profile-avatar-wrap { text-align: center; margin-bottom: var(--space-4); }
.mid-avatar { width: 84px; height: 84px; background: var(--kb-primary); color: #fff; font-size: 30px; font-weight: 600; }
.info-list { display: flex; flex-direction: column; gap: var(--space-3); }
.info-row { display: flex; font-size: var(--type-label); }
.info-key { width: 64px; color: var(--kb-muted); }
.info-val { color: var(--kb-ink); }
.safety { margin-bottom: var(--space-3); }
.safety-title { font-size: var(--type-label); color: var(--kb-ink); font-weight: 600; display: flex; align-items: center; gap: 6px; }
.safety-level { font-size: var(--type-caption); color: var(--kb-success); margin-top: 4px; display: flex; align-items: center; gap: 4px; }
.pwd-btn { margin-top: var(--space-2); }

/* 动态 */
.feed { list-style: none; margin: 0; padding: 0; }
.feed-item { display: flex; align-items: center; gap: var(--space-3); padding: 9px 0; font-size: var(--type-label); }
.dot { width: 7px; height: 7px; border-radius: 50%; background: var(--kb-primary-light-5); flex-shrink: 0; }
.feed-time { color: var(--kb-muted); width: 52px; flex-shrink: 0; font-size: 12px; }
.feed-icon { flex-shrink: 0; }
.feed-text { color: var(--kb-text); }

/* 收藏 */
.fav-title { font-size: var(--type-label); color: var(--kb-ink); font-weight: 600; margin-bottom: var(--space-3); display: flex; align-items: center; gap: 6px; }
.fav-title .el-icon { color: #e0a939; }
.fav-item { display: flex; align-items: center; gap: var(--space-3); padding: 8px 0; }
.fav-doc-icon { width: 30px; height: 30px; border-radius: 6px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; color: var(--kb-primary); }
.fav-meta { flex: 1; min-width: 0; }
.fav-name { font-size: var(--type-label); color: var(--kb-ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.fav-date { font-size: 11px; color: var(--kb-muted); margin-top: 2px; }
.fav-more { color: var(--kb-faint); cursor: pointer; }

/* 图表占位 */
.seg { display: flex; gap: 4px; }
.seg-item { font-size: 12px; padding: 3px 10px; border-radius: 4px; cursor: pointer; color: var(--kb-muted); }
.seg-item.active { background: var(--kb-primary); color: #fff; }
.chart-ph {
  height: 150px; border: 1px dashed var(--kb-border); border-radius: var(--kb-radius-sm);
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: var(--space-2);
}

/* 快捷设置 */
.quick-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--space-3); }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 6px; cursor: pointer; }
.quick-icon { width: 42px; height: 42px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
.quick-label { font-size: 11px; color: var(--kb-text); }
</style>

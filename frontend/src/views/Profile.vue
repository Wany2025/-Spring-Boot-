<template>
  <div class="app-page profile-page">
    <!-- 顶部 Banner -->
    <div class="profile-banner surface">
      <div class="banner-bg"></div>
      <div class="banner-inner">
        <div class="banner-avatar" @click="triggerAvatarUpload">
          <el-avatar :size="72" class="big-avatar" :src="user?.avatar || undefined">
            {{ avatarText }}
          </el-avatar>
          <span class="avatar-cam"><el-icon :size="14"><Camera /></el-icon></span>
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
          <el-button class="edit-btn" :icon="EditPen" @click="openEdit">编辑资料</el-button>
        </div>
      </div>
      <input ref="avatarInput" type="file" accept="image/*" style="display:none" @change="onAvatarChange" />
    </div>

    <!-- 统计卡片行 -->
    <el-row :gutter="16" class="stat-row" v-loading="loading">
      <el-col :span="6" v-for="s in statCards" :key="s.label">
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
            <el-avatar :size="84" class="mid-avatar" :src="user?.avatar || undefined">
              {{ avatarText }}
            </el-avatar>
          </div>
          <div class="info-list">
            <div class="info-row"><span class="info-key">姓名</span><span class="info-val">{{ user?.realName || '—' }}</span></div>
            <div class="info-row"><span class="info-key">账号</span><span class="info-val">{{ user?.username || '—' }}</span></div>
            <div class="info-row"><span class="info-key">角色</span><span class="info-val">{{ roleText }}</span></div>
            <div class="info-row"><span class="info-key">部门</span><span class="info-val">{{ user?.deptName || '未分配' }}</span></div>
            <div class="info-row"><span class="info-key">邮箱</span><span class="info-val">{{ user?.email || '未设置' }}</span></div>
          </div>
          <el-divider />
          <div class="safety">
            <div class="safety-title"><el-icon><Lock /></el-icon> 账号安全</div>
            <div class="safety-level"><el-icon class="ok"><CircleCheckFilled /></el-icon> 安全等级：高</div>
          </div>
          <el-button class="pwd-btn" :icon="Lock" style="width:100%" @click="openPwd">修改密码</el-button>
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
                <li v-for="(f, i) in activities" :key="i" class="feed-item">
                  <span class="dot"></span>
                  <span class="feed-time">{{ f.time }}</span>
                  <span class="feed-icon" :style="{ color: feedColor(f.type) }"><el-icon><component :is="feedIcon(f.type)" /></el-icon></span>
                  <span class="feed-text">{{ f.text }}</span>
                </li>
                <li v-if="activities.length === 0" class="feed-item muted">暂无动态</li>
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
              <div class="fav-title"><el-icon><StarFilled /></el-icon> 我的收藏</div>
              <div v-for="(f, i) in favorites" :key="f.docId" class="fav-item" @click="openDoc(f.docId)">
                <span class="fav-doc-icon" :style="{ background: favBg[i % favBg.length] }"><el-icon><Document /></el-icon></span>
                <div class="fav-meta">
                  <div class="fav-name">{{ f.docTitle }}</div>
                  <div class="fav-date">{{ f.createTime }}</div>
                </div>
                <el-icon class="fav-more"><MoreFilled /></el-icon>
              </div>
              <div v-if="favorites.length === 0" class="muted" style="padding:12px 0">暂无收藏</div>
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
                <div v-if="trend.length" class="trend-list">
                  <div v-for="t in trend" :key="t.date" class="trend-row">
                    <span class="trend-date">{{ t.date }}</span>
                    <span class="trend-bar" :style="{ width: Math.min(t.count * 20, 120) + 'px' }"></span>
                    <span class="trend-count">{{ t.count }} 篇</span>
                  </div>
                </div>
                <el-icon v-else :size="40" color="var(--kb-primary-light-5)"><TrendCharts /></el-icon>
                <p v-if="trend.length" class="muted">近 7 天每日创建文档数</p>
                <p v-else class="muted">近 7 天暂无创建文档</p>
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
                <div v-for="q in quicks" :key="q.label" class="quick-item" @click="onQuick(q.label)">
                  <span class="quick-icon" :style="{ background: q.bg, color: q.color }"><el-icon :size="18"><component :is="q.icon" /></el-icon></span>
                  <span class="quick-label">{{ q.label }}</span>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>
      </el-col>
    </el-row>

    <!-- 编辑资料弹窗 -->
    <el-dialog v-model="editVisible" title="编辑资料" width="460px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="头像">
          <div class="edit-avatar-row">
            <el-avatar :size="64" :src="editForm.avatar || undefined">{{ editAvatarText }}</el-avatar>
            <el-button size="small" :loading="uploadingAvatar" @click="triggerAvatarUpload">上传新头像</el-button>
          </div>
        </el-form-item>
        <el-form-item label="用户名">
          <el-input v-model="editForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="真实姓名">
          <el-input v-model="editForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" placeholder="请输入邮箱" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSaveProfile">保存</el-button>
      </template>
    </el-dialog>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="pwdVisible" title="修改密码" width="440px">
      <el-form :model="pwdForm" label-width="80px">
        <el-form-item label="原密码">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onChangePwd">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  EditPen, ChatLineRound, Lock, CircleCheckFilled, Lightning, StarFilled,
  MoreFilled, Document, TrendCharts, Setting, Files, Star, Clock, Plus,
  Bell, View, Operation, Camera
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { profileApi } from '@/api'
import type { ProfileStatsVO, ActivityVO, FavoriteVO, TrendPointVO } from '@/api/types'

const store = useUserStore()
const router = useRouter()
const user = computed(() => store.user)
const avatarText = computed(() => (user.value?.realName || user.value?.username || '?').charAt(0).toUpperCase())
const roleText = computed(() => {
  const r = user.value?.role
  if (r === 'ADMIN') return '管理员'
  if (r === 'OWNER') return '空间主'
  return '企业员工'
})

// ===== 真实数据 =====
const stats = ref<ProfileStatsVO>({ docCount: 0, favoriteCount: 0, footprintCount: 0, contributionCount: 0 })
const activities = ref<ActivityVO[]>([])
const favorites = ref<FavoriteVO[]>([])
const trend = ref<TrendPointVO[]>([])
const loading = ref(false)

// 统计卡片配置（value 从接口数据动态取）
const statCards = computed(() => [
  { label: '我的文档', value: stats.value.docCount, unit: '篇', icon: Files, bg: 'var(--kb-primary-soft)', color: 'var(--kb-primary)' },
  { label: '我的收藏', value: stats.value.favoriteCount, unit: '篇', icon: Star, bg: '#f3ecfb', color: '#8b5cf6' },
  { label: '我的足迹', value: stats.value.footprintCount, unit: '次', icon: Clock, bg: '#e6f6ee', color: '#2f7d5b' },
  { label: '我的贡献', value: stats.value.contributionCount, unit: '篇', icon: Plus, bg: '#fdeee3', color: '#e07b39' }
])

// 动态的图标/颜色映射
function feedIcon(type: string) {
  if (type === 'CREATE') return Plus
  if (type === 'BROWSE') return Document
  if (type === 'FAVORITE') return StarFilled
  return Clock
}
function feedColor(type: string) {
  if (type === 'CREATE') return '#2f7d5b'
  if (type === 'BROWSE') return 'var(--kb-primary)'
  if (type === 'FAVORITE') return '#e0a939'
  return 'var(--kb-muted)'
}

// 收藏列表（套个 bg 颜色，纯展示）
const favBg = ['var(--kb-primary-soft)', '#e6f6ee', '#fdeee3', '#f3ecfb']

// ===== 编辑资料 / 修改密码 =====
const editVisible = ref(false)
const pwdVisible = ref(false)
const saving = ref(false)
const editForm = ref({ username: '', realName: '', email: '', avatar: '' })
const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

const editAvatarText = computed(() =>
  (editForm.value.realName || editForm.value.username || '?').charAt(0).toUpperCase()
)

function openEdit() {
  editForm.value.username = user.value?.username || ''
  editForm.value.realName = user.value?.realName || ''
  editForm.value.email = user.value?.email || ''
  editForm.value.avatar = user.value?.avatar || ''
  editVisible.value = true
}

async function onSaveProfile() {
  saving.value = true
  try {
    const updated = await profileApi.updateProfile({
      username: editForm.value.username,
      realName: editForm.value.realName,
      email: editForm.value.email
    })
    // 头像可能已通过上传单独更新，合并进最新用户对象
    if (editForm.value.avatar) updated.avatar = editForm.value.avatar
    store.user = updated
    localStorage.setItem('kb_user', JSON.stringify(updated))
    ElMessage.success('资料已更新')
    editVisible.value = false
  } finally {
    saving.value = false
  }
}

// ===== 头像上传 =====
const avatarInput = ref<HTMLInputElement>()
const uploadingAvatar = ref(false)

function triggerAvatarUpload() {
  avatarInput.value?.click()
}

async function onAvatarChange(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file) return
  uploadingAvatar.value = true
  try {
    const url = await profileApi.uploadAvatar(file)
    if (store.user) {
      store.user.avatar = url
      localStorage.setItem('kb_user', JSON.stringify(store.user))
    }
    // 同步更新编辑弹窗里的头像预览
    editForm.value.avatar = url
    ElMessage.success('头像已更新')
  } finally {
    uploadingAvatar.value = false
    // 清空 input，允许重复选同一个文件
    if (avatarInput.value) avatarInput.value.value = ''
  }
}

function openPwd() {
  pwdForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  pwdVisible.value = true
}

async function onChangePwd() {
  if (!pwdForm.value.newPassword || pwdForm.value.newPassword !== pwdForm.value.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  saving.value = true
  try {
    await profileApi.changePassword({
      oldPassword: pwdForm.value.oldPassword,
      newPassword: pwdForm.value.newPassword
    })
    ElMessage.success('密码已修改')
    pwdVisible.value = false
  } finally {
    saving.value = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    const [s, a, f, t] = await Promise.all([
      profileApi.stats(),
      profileApi.activities(),
      profileApi.favorites(),
      profileApi.trend(7)
    ])
    stats.value = s
    activities.value = a || []
    favorites.value = f || []
    trend.value = t || []
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)

function openDoc(id: number) {
  router.push(`/documents/${id}`)
}

function onQuick(label: string) {
  if (label === '修改密码') {
    openPwd()
  } else {
    ElMessage.info(`${label}功能即将上线`)
  }
}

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
  min-height: 200px;
}
.banner-bg {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(90deg, rgba(15,30,80,0.55) 0%, rgba(15,30,80,0.2) 45%, transparent 75%),
    url('/images/profile-banner.png') center/cover no-repeat;
}
.banner-inner {
  position: relative;
  display: flex;
  align-items: flex-end;
  gap: var(--space-5);
  padding: 0 var(--space-6) var(--space-5);
  min-height: 200px;
}
.banner-avatar { position: relative; cursor: pointer; }
.banner-avatar .big-avatar {
  border: 4px solid var(--kb-surface);
  background: var(--kb-primary);
  color: #fff;
  font-size: 28px;
  font-weight: 600;
  box-shadow: var(--kb-shadow-hover);
}
.avatar-cam {
  position: absolute; right: -2px; bottom: -2px;
  width: 24px; height: 24px; border-radius: 50%;
  background: var(--kb-primary); color: #fff;
  display: flex; align-items: center; justify-content: center;
  border: 2px solid var(--kb-surface);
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
.panel { border-radius: var(--kb-radius); padding: var(--space-4); margin-bottom: var(--space-4); height: 100%; box-sizing: border-box; display: flex; flex-direction: column; }
.panel-head {
  display: flex; justify-content: space-between; align-items: center;
  font-weight: 600; color: var(--kb-ink); font-size: var(--type-subtitle);
  margin-bottom: var(--space-4); flex-shrink: 0;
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
.trend-list { width: 100%; padding: 0 var(--space-4); display: flex; flex-direction: column; gap: 4px; }
.trend-row { display: flex; align-items: center; gap: var(--space-3); font-size: 12px; }
.trend-date { width: 44px; color: var(--kb-muted); flex-shrink: 0; }
.trend-bar { height: 8px; border-radius: 4px; background: var(--kb-primary); opacity: 0.7; }
.trend-count { color: var(--kb-text); }

/* 快捷设置 */
.quick-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--space-3); }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 6px; cursor: pointer; }
.quick-icon { width: 42px; height: 42px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
.quick-label { font-size: 11px; color: var(--kb-text); }

/* 编辑弹窗头像行 */
.edit-avatar-row { display: flex; align-items: center; gap: var(--space-4); }
.edit-avatar-row .el-avatar { background: var(--kb-primary); color: #fff; font-size: 22px; font-weight: 600; }
</style>

<template>
  <div class="auth-page">
    <section class="brand-pane">
      <div class="brand-glow" />
      <svg class="brand-grid" viewBox="0 0 600 600" aria-hidden="true">
        <defs>
          <pattern id="grid" width="42" height="42" patternUnits="userSpaceOnUse">
            <path d="M42 0H0V42" fill="none" stroke="rgba(255,255,255,0.055)" stroke-width="1" />
          </pattern>
        </defs>
        <rect width="600" height="600" fill="url(#grid)" />
        <circle cx="470" cy="180" r="150" fill="none" stroke="rgba(255,255,255,0.09)" />
        <circle cx="470" cy="180" r="105" fill="none" stroke="rgba(255,255,255,0.07)" />
        <circle cx="470" cy="180" r="60" fill="none" stroke="rgba(255,255,255,0.06)" />
      </svg>

      <div class="brand-inner">
        <div class="brand-top">
          <span class="brand-mark"><el-icon :size="20"><Collection /></el-icon></span>
          <span class="brand-name">知库 <small>Enterprise knowledge base</small></span>
        </div>

        <div class="brand-copy">
          <div class="eyebrow">企业级智能知识平台</div>
          <h1>让知识<br />找得到、问得准、管得住</h1>
          <p>统一沉淀文档，混合检索召回，基于权限范围生成带引用的答案。</p>

          <div class="feature-list">
            <div class="feature" v-for="f in features" :key="f.title">
              <span class="feature-icon"><el-icon :size="17"><component :is="f.icon" /></el-icon></span>
              <span class="feature-text">
                <strong>{{ f.title }}</strong>
                <small>{{ f.desc }}</small>
              </span>
            </div>
          </div>
        </div>

        <div class="mock-card">
          <div class="mock-line wide" />
          <div class="mock-line" />
          <div class="mock-line short" />
          <div class="mock-hit"><el-icon :size="14"><Search /></el-icon> 已检索到 3 条相关片段</div>
        </div>

        <div class="brand-bottom">© 2026 企业智能知识库系统 · 毕业设计 MVP</div>
      </div>
    </section>

    <section class="form-pane">
      <div class="form-box">
        <div class="form-head">
          <h2>{{ activeTab === 'login' ? '欢迎回来' : '创建账号' }}</h2>
          <p>{{ activeTab === 'login' ? '登录后继续访问你的知识空间' : '注册后可使用知识库与智能问答' }}</p>
        </div>

        <div class="switcher">
          <button :class="{ on: activeTab === 'login' }" @click="activeTab = 'login'">登录</button>
          <button :class="{ on: activeTab === 'register' }" @click="activeTab = 'register'">注册</button>
        </div>

        <el-form
          v-if="activeTab === 'login'"
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="0"
          size="large"
          class="auth-form"
        >
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              show-password
              :prefix-icon="Lock"
              @keyup.enter="onSubmit"
            />
          </el-form-item>
          <el-button type="primary" :loading="loading" class="submit-btn" @click="onSubmit">登 录</el-button>
        </el-form>

        <el-form
          v-else
          ref="regFormRef"
          :model="regForm"
          :rules="regRules"
          label-width="0"
          size="large"
          class="auth-form"
        >
          <el-form-item prop="username">
            <el-input v-model="regForm.username" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="realName">
            <el-input v-model="regForm.realName" placeholder="真实姓名" :prefix-icon="Avatar" />
          </el-form-item>
          <el-form-item prop="email">
            <el-input v-model="regForm.email" placeholder="邮箱（选填）" :prefix-icon="Message" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="regForm.password" type="password" placeholder="密码" show-password :prefix-icon="Lock" />
          </el-form-item>
          <el-button type="primary" :loading="loading" class="submit-btn" @click="onRegister">注 册</el-button>
        </el-form>

        <div class="demo-box" v-if="activeTab === 'login'">
          <div class="demo-title">演示账号 <span>密码均为 123</span></div>
          <div class="demo-list">
            <button v-for="d in demos" :key="d.user" @click="fillDemo(d.user)">
              <strong>{{ d.user }}</strong><small>{{ d.role }}</small>
            </button>
          </div>
        </div>
      </div>
      <div class="form-foot">权限范围内的内容才可检索与引用</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  User, Lock, Avatar, Message, Collection, Search, FolderOpened, MagicStick
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const store = useUserStore()

const features = [
  { title: '统一沉淀', desc: '上传解析、在线编辑、版本留痕', icon: FolderOpened },
  { title: '混合检索', desc: '关键词 BM25 + 语义向量融合', icon: Search },
  { title: '可信问答', desc: '权限过滤、片段引用、知识不足兜底', icon: MagicStick }
]
const demos = [
  { user: 'admin', role: '管理员' },
  { user: 'owner', role: '空间主' },
  { user: 'member', role: '成员' }
]

const activeTab = ref('login')
const loading = ref(false)

const formRef = ref<FormInstance>()
const form = reactive({ username: '', password: '' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const regFormRef = ref<FormInstance>()
const regForm = reactive({ username: '', realName: '', email: '', password: '' })
const regRules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [{ required: true, min: 3, message: '密码至少 3 位', trigger: 'blur' }]
}

function fillDemo(user: string) {
  form.username = user
  form.password = '123'
}

async function onSubmit() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await store.login(form.username, form.password)
      ElMessage.success('登录成功')
      router.push('/spaces')
    } finally {
      loading.value = false
    }
  })
}

async function onRegister() {
  if (!regFormRef.value) return
  await regFormRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const { authApi } = await import('@/api')
      await authApi.register(regForm)
      ElMessage.success('注册成功，请登录')
      activeTab.value = 'login'
      form.username = regForm.username
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.auth-page { display: flex; height: 100vh; overflow: hidden; }

.brand-pane {
  position: relative;
  flex: 1 1 52%;
  min-width: 0;
  background: linear-gradient(150deg, #1d2140 0%, #2b2a6b 55%, #3f3aa0 100%);
  color: #fff;
  overflow: hidden;
}
.brand-glow {
  position: absolute;
  width: 560px;
  height: 560px;
  right: -180px;
  top: -160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(129, 118, 255, 0.42), transparent 65%);
}
.brand-grid { position: absolute; inset: 0; width: 100%; height: 100%; }
.brand-inner {
  position: relative;
  height: 100%;
  padding: 40px 56px 32px;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}
.brand-top { display: flex; align-items: center; gap: 12px; }
.brand-mark {
  width: 38px; height: 38px; border-radius: 11px;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #7c72ff, #564bec);
  box-shadow: 0 8px 22px rgba(79, 70, 229, 0.5);
}
.brand-name { font-size: 18px; font-weight: 600; letter-spacing: 1px; display: flex; flex-direction: column; }
.brand-name small { font-size: 10px; font-weight: 400; letter-spacing: 0.5px; color: #a8aee0; margin-top: 2px; }

.brand-copy { margin-top: auto; max-width: 460px; }
.eyebrow {
  display: inline-block;
  font-size: 11px;
  letter-spacing: 2px;
  color: #b9b5ff;
  border: 1px solid rgba(185, 181, 255, 0.35);
  border-radius: 20px;
  padding: 5px 12px;
  margin-bottom: 22px;
}
.brand-copy h1 {
  font-size: 38px;
  line-height: 1.35;
  font-weight: 600;
  letter-spacing: 1px;
  margin: 0 0 16px;
}
.brand-copy p { font-size: 14px; line-height: 1.8; color: #c3c6e8; margin: 0; max-width: 400px; }

.feature-list { margin-top: 34px; display: flex; flex-direction: column; gap: 18px; }
.feature { display: flex; align-items: center; gap: 14px; }
.feature-icon {
  width: 34px; height: 34px; flex-shrink: 0;
  border-radius: 9px;
  display: flex; align-items: center; justify-content: center;
  background: rgba(255, 255, 255, 0.11);
  color: #cfcaff;
}
.feature-text { display: flex; flex-direction: column; gap: 3px; }
.feature-text strong { font-size: 14px; font-weight: 500; }
.feature-text small { font-size: 12px; color: #a9afd8; }

.mock-card {
  position: absolute;
  right: 46px;
  bottom: 96px;
  width: 210px;
  padding: 16px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(6px);
}
.mock-line { height: 7px; border-radius: 4px; background: rgba(255, 255, 255, 0.2); margin-bottom: 9px; }
.mock-line.wide { width: 90%; }
.mock-line:not(.wide):not(.short) { width: 70%; }
.mock-line.short { width: 45%; }
.mock-hit {
  margin-top: 14px; padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  display: flex; align-items: center; gap: 6px;
  font-size: 11px; color: #d5d2ff;
}
.brand-bottom { margin-top: auto; padding-top: 28px; font-size: 11px; color: #868ec4; }

.form-pane {
  flex: 0 0 48%;
  background: var(--kb-surface);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  box-sizing: border-box;
}
.form-box { width: 100%; max-width: 380px; }
.form-head h2 { margin: 0; font-size: 26px; font-weight: 600; color: var(--kb-ink); letter-spacing: -0.4px; }
.form-head p { margin: 8px 0 0; font-size: 13px; color: var(--kb-muted); }

.switcher {
  display: flex;
  gap: 4px;
  padding: 4px;
  margin: 28px 0 24px;
  background: var(--kb-bg);
  border: 1px solid var(--kb-border);
  border-radius: 10px;
}
.switcher button {
  flex: 1;
  height: 36px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: var(--kb-muted);
  font-size: 14px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s;
}
.switcher button.on {
  background: var(--kb-surface);
  color: var(--kb-primary);
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(27, 30, 43, 0.09);
}

.auth-form :deep(.el-form-item) { margin-bottom: 18px; }
.auth-form :deep(.el-input__wrapper) { padding: 2px 12px; }
.submit-btn {
  width: 100%;
  height: 44px;
  margin-top: 6px;
  font-size: 15px;
  letter-spacing: 2px;
  background: linear-gradient(135deg, #6157ec, #4f46e5);
  border: none;
  box-shadow: 0 8px 18px rgba(79, 70, 229, 0.24);
}
.submit-btn:hover { background: linear-gradient(135deg, #564bec, #4338ca); }

.demo-box {
  margin-top: 28px;
  padding: 14px 16px;
  border: 1px dashed var(--kb-border);
  border-radius: var(--kb-radius);
  background: var(--kb-bg);
}
.demo-title { font-size: 12px; color: var(--kb-text); font-weight: 500; margin-bottom: 10px; }
.demo-title span { color: var(--kb-muted); font-weight: 400; margin-left: 6px; }
.demo-list { display: flex; gap: 8px; }
.demo-list button {
  flex: 1;
  padding: 8px 6px;
  border: 1px solid var(--kb-border);
  border-radius: var(--kb-radius-sm);
  background: var(--kb-surface);
  display: flex; flex-direction: column; align-items: center; gap: 2px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s;
}
.demo-list button:hover { border-color: var(--kb-primary); background: var(--kb-primary-soft); }
.demo-list strong { font-size: 12px; color: var(--kb-ink); }
.demo-list small { font-size: 10px; color: var(--kb-muted); }
.form-foot { margin-top: 32px; font-size: 12px; color: #a9adbd; }

@media (max-width: 960px) {
  .brand-pane { display: none; }
  .form-pane { flex: 1 1 100%; }
}
</style>

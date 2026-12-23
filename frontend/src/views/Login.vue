<template>
  <div class="auth-page">
    <section class="brand-pane">
      <div class="brand-inner">
        <div class="brand-top">
          <span class="brand-mark"><el-icon :size="19"><Collection /></el-icon></span>
          <span class="brand-name">知库 <small>Enterprise knowledge base</small></span>
        </div>

        <div class="brand-copy">
          <div class="eyebrow"><span class="rule" />企业级智能知识平台</div>
          <h1>让知识找得到、<br />问得准、管得住</h1>
          <p>统一沉淀文档，混合检索召回，基于权限范围生成带引用的答案。</p>

          <div class="feature-list">
            <div class="feature" v-for="(f, i) in features" :key="f.title">
              <span class="feature-no">{{ String(i + 1).padStart(2, '0') }}</span>
              <span class="feature-text">
                <strong>{{ f.title }}</strong>
                <small>{{ f.desc }}</small>
              </span>
            </div>
          </div>

          <div class="mock-card">
            <div class="mock-head"><el-icon :size="14"><Search /></el-icon> 检索结果示意</div>
            <div class="mock-line wide" />
            <div class="mock-line" />
            <div class="mock-line short" />
            <div class="mock-hit">权限范围内命中 3 条相关片段</div>
          </div>
        </div>

        <div class="brand-bottom">© 2026 企业智能知识库系统 · 毕业设计 MVP</div>
      </div>
    </section>

    <section class="form-pane">
      <div class="form-box">
        <div class="form-mobile-brand">
          <span class="brand-mark"><el-icon :size="18"><Collection /></el-icon></span>
          <strong>知库</strong>
        </div>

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
  User, Lock, Avatar, Message, Collection, Search
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const store = useUserStore()

const features = [
  { title: '统一沉淀', desc: '上传解析、在线编辑、版本留痕' },
  { title: '混合检索', desc: '关键词 BM25 + 语义向量融合' },
  { title: '可信问答', desc: '权限过滤、片段引用、知识不足兜底' }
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

/* 左：素净深色品牌面，靠留白与细线建立层级 */
.brand-pane {
  position: relative;
  flex: 1 1 52%;
  min-width: 0;
  background: var(--kb-shell);
  color: var(--kb-shell-text);
  overflow-y: auto;
}
.brand-inner {
  position: relative;
  min-height: 100%;
  max-width: 600px;
  padding: var(--space-10) var(--space-12) var(--space-8);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}
.brand-top {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding-bottom: var(--space-6);
  border-bottom: 1px solid var(--kb-shell-line);
}
.brand-mark {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border-radius: var(--kb-radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--kb-shell-accent);
  background: var(--kb-shell-alt);
  border: 1px solid var(--kb-shell-line);
}
.brand-name {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  font-size: var(--type-subtitle);
  font-weight: 600;
  letter-spacing: 0.5px;
}
.brand-name small { font-size: var(--type-caption); font-weight: 400; color: var(--kb-shell-muted); }

.brand-copy { margin-top: auto; margin-bottom: auto; padding: var(--space-10) 0; }
.eyebrow {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--type-caption);
  letter-spacing: 2px;
  color: var(--kb-shell-accent);
  margin-bottom: var(--space-6);
}
.rule { width: 28px; height: 1px; background: var(--kb-shell-accent); }
.brand-copy h1 {
  font-size: var(--type-display);
  line-height: 1.45;
  font-weight: 600;
  margin: 0 0 var(--space-4);
}
.brand-copy p {
  font-size: var(--type-body);
  line-height: 1.8;
  color: var(--kb-shell-muted);
  margin: 0;
  max-width: 400px;
}

.feature-list {
  margin-top: var(--space-8);
  border-top: 1px solid var(--kb-shell-line);
}
.feature {
  display: flex;
  align-items: flex-start;
  gap: var(--space-5);
  padding: var(--space-4) 0;
  border-bottom: 1px solid var(--kb-shell-line);
}
.feature-no {
  width: 24px;
  flex-shrink: 0;
  font-size: var(--type-caption);
  line-height: 1.8;
  letter-spacing: 1px;
  color: var(--kb-shell-accent);
  font-variant-numeric: tabular-nums;
}
.feature-text { display: flex; flex-direction: column; gap: 2px; }
.feature-text strong { font-size: var(--type-body); font-weight: 500; color: var(--kb-shell-text); }
.feature-text small { font-size: var(--type-caption); color: var(--kb-shell-muted); }

.mock-card {
  width: 260px;
  max-width: 100%;
  margin-top: var(--space-8);
  padding: var(--space-4);
  border: 1px solid var(--kb-shell-line);
  border-radius: var(--kb-radius);
  background: rgba(255, 255, 255, 0.02);
}
.mock-head {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--kb-shell-line);
  margin-bottom: var(--space-3);
  font-size: var(--type-caption);
  color: var(--kb-shell-accent);
}
.mock-line { height: 6px; border-radius: 3px; background: rgba(255, 255, 255, 0.14); margin-bottom: var(--space-2); }
.mock-line.wide { width: 90%; }
.mock-line:not(.wide):not(.short) { width: 70%; }
.mock-line.short { width: 45%; }
.mock-hit {
  margin-top: var(--space-3);
  padding-top: var(--space-3);
  border-top: 1px solid var(--kb-shell-line);
  font-size: var(--type-caption);
  color: var(--kb-shell-muted);
}
.brand-bottom { font-size: var(--type-caption); color: var(--kb-shell-muted); }

/* 右：表单 */
.form-pane {
  flex: 0 0 48%;
  background: var(--kb-surface);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--space-10);
  box-sizing: border-box;
  overflow-y: auto;
}
.form-box { width: 100%; max-width: 380px; }
.form-mobile-brand { display: none; }
.form-head h2 {
  margin: 0;
  font-size: var(--type-headline);
  line-height: 1.4;
  font-weight: 600;
  color: var(--kb-ink);
}
.form-head p { margin: var(--space-2) 0 0; font-size: var(--type-label); color: var(--kb-muted); }

.switcher {
  display: flex;
  gap: var(--space-6);
  margin: var(--space-8) 0 var(--space-6);
  border-bottom: 1px solid var(--kb-border);
}
.switcher button {
  position: relative;
  height: 40px;
  padding: 0 2px;
  border: 0;
  background: transparent;
  color: var(--kb-muted);
  font-size: var(--type-body);
  font-family: inherit;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-standard);
}
.switcher button:hover { color: var(--kb-ink); }
.switcher button.on { color: var(--kb-primary); font-weight: 600; }
.switcher button.on::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  background: var(--kb-primary);
}

.auth-form :deep(.el-form-item) { margin-bottom: var(--space-4); }
.auth-form :deep(.el-input__wrapper) { padding: 2px var(--space-3); min-height: 44px; }
.submit-btn {
  width: 100%;
  height: 44px;
  margin-top: var(--space-2);
  font-size: var(--type-subtitle);
  font-weight: 600;
  letter-spacing: 2px;
  background: var(--kb-primary);
  border: none;
  box-shadow: none;
}
.submit-btn.el-button:hover { background: var(--kb-primary-hover); }
.submit-btn:active { transform: scale(0.985); }

.demo-box {
  margin-top: var(--space-8);
  padding: var(--space-4);
  border: 1px solid var(--kb-border);
  border-radius: var(--kb-radius);
  background: var(--kb-surface-alt);
}
.demo-title { font-size: var(--type-caption); color: var(--kb-text); font-weight: 600; margin-bottom: var(--space-3); }
.demo-title span { color: var(--kb-muted); font-weight: 400; margin-left: var(--space-2); }
.demo-list { display: flex; gap: var(--space-2); }
.demo-list button {
  flex: 1;
  min-height: 44px;
  padding: var(--space-2);
  border: 1px solid var(--kb-border);
  border-radius: var(--kb-radius-sm);
  background: var(--kb-surface);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  font-family: inherit;
  cursor: pointer;
  transition: border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard),
    transform var(--dur-fast) var(--ease-standard);
}
.demo-list button:hover { border-color: var(--kb-primary-light-5); background: var(--kb-primary-soft); }
.demo-list button:active { transform: scale(0.97); }
.demo-list strong { font-size: var(--type-caption); color: var(--kb-ink); font-weight: 600; }
.demo-list small { font-size: var(--type-caption); color: var(--kb-muted); }
.form-foot { margin-top: var(--space-8); font-size: var(--type-caption); color: var(--kb-faint); }

@media (max-width: 960px) {
  .brand-pane { display: none; }
  .form-pane { flex: 1 1 100%; }
  .form-mobile-brand {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    margin-bottom: var(--space-10);
  }
  .form-mobile-brand strong { font-size: var(--type-subtitle); font-weight: 600; color: var(--kb-ink); }
  .form-mobile-brand .brand-mark {
    color: var(--kb-primary);
    background: var(--kb-primary-soft);
    border-color: var(--kb-border);
  }
}

@media (max-height: 780px) {
  .mock-card { display: none; }
  .brand-copy { padding: var(--space-6) 0; }
}
</style>

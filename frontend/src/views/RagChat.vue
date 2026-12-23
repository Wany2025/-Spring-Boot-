<template>
  <div class="rag-page">
    <div class="conv-pane">
      <div class="conv-head">
        <span>对话</span>
        <el-button type="primary" size="small" :icon="Plus" @click="newChat">新对话</el-button>
      </div>
      <div class="conv-list" v-loading="loadingConv">
        <div
          v-for="c in conversations"
          :key="c.id"
          class="conv-item"
          :class="{ active: c.id === currentId }"
          @click="selectConv(c.id)"
        >
          <el-icon><ChatDotRound /></el-icon>
          <span class="conv-title">{{ c.title }}</span>
          <el-dropdown trigger="click" @click.stop @command="() => delConv(c.id)">
            <el-icon class="conv-del"><Delete /></el-icon>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item :icon="Delete">删除对话</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <el-empty v-if="!loadingConv && conversations.length === 0" description="开始第一次提问" :image-size="60" />
      </div>
    </div>

    <div class="chat-pane">
      <div class="chat-messages" ref="msgBox">
        <div v-if="messages.length === 0" class="welcome">
          <el-icon :size="48" class="welcome-icon"><MagicStick /></el-icon>
          <h2>智能问答助手</h2>
          <p>基于知识库内容，结合全文 + 向量混合检索，为你生成带引用的回答</p>
          <div class="suggest">
            <el-tag v-for="s in suggestions" :key="s" class="sug" @click="ask(s)">{{ s }}</el-tag>
          </div>
        </div>

        <div v-for="m in messages" :key="m.id" class="msg" :class="m.role">
          <el-avatar :size="32" :class="'ava-' + m.role">
            {{ m.role === 'user' ? '我' : 'AI' }}
          </el-avatar>
          <div class="msg-body">
            <div class="msg-content doc-content" v-html="render(m.content)"></div>
            <div v-if="m.citations && m.citations.length" class="citations">
              <div class="cit-title">引用来源（{{ m.citations.length }}）</div>
              <div
                v-for="(c, i) in m.citations"
                :key="i"
                class="cit-item"
                @click="openDoc(c.docId)"
              >
                <el-icon><Document /></el-icon>
                <span>[{{ i + 1 }}] {{ c.docTitle }} · 片段 #{{ c.chunkIndex + 1 }}</span>
              </div>
            </div>
            <div v-if="m.confidence !== undefined" class="conf">
              置信度：<el-tag size="small" :type="confType(m.confidence)">{{ (m.confidence * 100).toFixed(0) }}%</el-tag>
            </div>
          </div>
        </div>

        <div v-if="asking" class="msg assistant">
          <el-avatar :size="32" class="ava-assistant">AI</el-avatar>
          <div class="msg-body waiting-box">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span class="waiting-text">正在检索知识库并生成回答{{ dots }}</span>
            <span class="waiting-time">已等待 {{ elapsed }} 秒</span>
          </div>
        </div>
      </div>

      <div class="chat-input">
        <el-input
          v-model="question"
          type="textarea"
          :rows="2"
          placeholder="输入你的问题，回车发送（Shift+Enter 换行）"
          resize="none"
          @keydown.enter.exact.prevent="send"
        />
        <el-button type="primary" :icon="Promotion" :loading="asking" @click="send" class="send-btn">发送</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, ChatDotRound, Delete, MagicStick, Document, Loading, Promotion } from '@element-plus/icons-vue'
import { ragApi } from '@/api'
import { renderMarkdown } from '@/utils/markdown'
import type { ConversationVO, RagMessageVO } from '@/api/types'

const router = useRouter()
const conversations = ref<ConversationVO[]>([])
const currentId = ref<number | null>(null)
const messages = ref<RagMessageVO[]>([])
const question = ref('')
const asking = ref(false)
const loadingConv = ref(false)
const msgBox = ref<HTMLElement>()

// 等待提示用：实时秒数 + 跳动的省略号
const elapsed = ref(0)
const dots = ref('')
let waitTimer: number | undefined
let dotTimer: number | undefined

function startWaitTimer() {
  stopWaitTimer()
  elapsed.value = 0
  dots.value = ''
  waitTimer = window.setInterval(() => {
    elapsed.value += 1
  }, 1000)
  let dotCount = 0
  dotTimer = window.setInterval(() => {
    dotCount = (dotCount + 1) % 4
    dots.value = '.'.repeat(dotCount)
  }, 400)
}
function stopWaitTimer() {
  if (waitTimer) { clearInterval(waitTimer); waitTimer = undefined }
  if (dotTimer) { clearInterval(dotTimer); dotTimer = undefined }
}

const suggestions = ['如何申请报销？', '公司年假政策是什么？', '新员工入职流程']

function render(md: string) {
  return renderMarkdown(md)
}
function confType(c: number): 'success' | 'warning' | 'danger' {
  return c >= 0.6 ? 'success' : c >= 0.3 ? 'warning' : 'danger'
}
function openDoc(id: number) {
  router.push(`/documents/${id}`)
}

async function loadConversations() {
  loadingConv.value = true
  try {
    conversations.value = await ragApi.conversations()
  } finally {
    loadingConv.value = false
  }
}

async function selectConv(id: number) {
  currentId.value = id
  messages.value = await ragApi.messages(id)
  scrollBottom()
}

function newChat() {
  currentId.value = null
  messages.value = []
  question.value = ''
}

async function delConv(id: number) {
  await ElMessageBox.confirm('确认删除该对话？', '提示', { type: 'warning' })
  await ragApi.removeConversation(id)
  ElMessage.success('已删除')
  if (currentId.value === id) newChat()
  loadConversations()
}

function ask(q: string) {
  question.value = q
  send()
}

async function send() {
  const q = question.value.trim()
  if (!q || asking.value) return
  const userMsg: RagMessageVO = {
    id: Date.now(),
    conversationId: currentId.value || 0,
    role: 'user',
    content: q
  }
  messages.value.push(userMsg)
  question.value = ''
  asking.value = true
  startWaitTimer()
  scrollBottom()
  try {
    const res = await ragApi.ask({ conversationId: currentId.value || undefined, question: q })
    if (!currentId.value) {
      currentId.value = res.conversationId
      await loadConversations()
    }
    messages.value = await ragApi.messages(res.conversationId)
  } catch {
    // error already shown by interceptor
  } finally {
    asking.value = false
    stopWaitTimer()
    scrollBottom()
  }
}

function scrollBottom() {
  nextTick(() => {
    if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
  })
}

onMounted(loadConversations)
onUnmounted(stopWaitTimer)
</script>

<style scoped>
.rag-page { display: flex; height: 100%; }
.conv-pane {
  width: 260px;
  flex-shrink: 0;
  background: var(--kb-surface);
  border-right: 1px solid var(--kb-border);
  display: flex;
  flex-direction: column;
}
.conv-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px;
  border-bottom: 1px solid var(--kb-border);
  font-weight: 600;
  color: var(--kb-ink);
}
.conv-list { flex: 1; overflow-y: auto; padding: 8px; }
.conv-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  border-radius: var(--kb-radius-sm);
  cursor: pointer;
  font-size: 13px;
  margin-bottom: 4px;
}
.conv-item:hover { background: var(--kb-bg); }
.conv-item.active { background: var(--kb-primary-soft); color: var(--kb-primary); font-weight: 500; }
.conv-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.conv-del { opacity: 0.4; }
.conv-del:hover { opacity: 1; color: var(--el-color-danger); }

.chat-pane { flex: 1; min-width: 0; display: flex; flex-direction: column; background: var(--kb-bg); }
.chat-messages { flex: 1; overflow-y: auto; padding: 24px 40px; }
.welcome { text-align: center; margin-top: 80px; color: var(--kb-muted); }
.welcome-icon { color: var(--kb-primary); }
.welcome h2 { color: var(--kb-ink); }
.suggest { margin-top: 20px; display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; }
.sug { cursor: pointer; padding: 6px 12px; }

.msg { display: flex; gap: 12px; margin-bottom: 20px; }
.msg.user { flex-direction: row-reverse; }
.msg-body { max-width: 75%; }
.msg.user .msg-body { text-align: right; }
.ava-user { background: var(--kb-primary); color: #fff; }
.ava-assistant { background: var(--kb-primary-deep); color: #fff; }
.msg-content {
  background: var(--kb-surface);
  padding: 12px 16px;
  border: 1px solid var(--kb-border);
  border-radius: var(--kb-radius);
  display: inline-block;
  text-align: left;
}
.msg.user .msg-content { background: var(--kb-primary-soft); border-color: transparent; }
.waiting-box {
  background: var(--kb-surface);
  padding: 10px 16px;
  border: 1px solid var(--kb-border);
  border-radius: var(--kb-radius);
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--kb-muted);
  font-size: 13px;
}
.waiting-time {
  margin-left: 4px;
  padding: 1px 8px;
  background: var(--kb-primary-soft);
  color: var(--kb-primary);
  border-radius: 10px;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}
.citations { margin-top: 8px; background: var(--kb-surface); border: 1px solid var(--kb-border); border-radius: var(--kb-radius-sm); padding: 10px; text-align: left; }
.cit-title { font-size: 12px; color: var(--kb-primary); font-weight: 600; margin-bottom: 6px; }
.cit-item { font-size: 13px; color: var(--kb-text); cursor: pointer; padding: 3px 0; display: flex; gap: 6px; align-items: center; }
.cit-item:hover { color: var(--kb-primary); text-decoration: underline; }
.conf { margin-top: 6px; font-size: 12px; color: var(--kb-muted); text-align: left; }

.chat-input {
  display: flex;
  gap: 10px;
  padding: 14px 40px 20px;
  background: var(--kb-surface);
  border-top: 1px solid var(--kb-border);
  align-items: flex-end;
}
.send-btn { height: 56px; }
</style>

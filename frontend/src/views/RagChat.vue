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
          <el-icon :size="48" color="#409eff"><MagicStick /></el-icon>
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
          <div class="msg-body"><el-icon class="is-loading"><Loading /></el-icon> 正在检索知识库并生成回答...</div>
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
import { ref, nextTick, onMounted } from 'vue'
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
    scrollBottom()
  }
}

function scrollBottom() {
  nextTick(() => {
    if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
  })
}

onMounted(loadConversations)
</script>

<style scoped>
.rag-page { display: flex; height: calc(100vh - 60px); }
.conv-pane {
  width: 260px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
}
.conv-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 14px;
  border-bottom: 1px solid #ebeef5;
  font-weight: 600;
}
.conv-list { flex: 1; overflow-y: auto; padding: 8px; }
.conv-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  margin-bottom: 4px;
}
.conv-item:hover { background: #f5f7fa; }
.conv-item.active { background: #ecf5ff; color: #409eff; }
.conv-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.conv-del { opacity: 0.4; }
.conv-del:hover { opacity: 1; color: #f56c6c; }

.chat-pane { flex: 1; display: flex; flex-direction: column; background: #f5f7fa; }
.chat-messages { flex: 1; overflow-y: auto; padding: 20px 40px; }
.welcome { text-align: center; margin-top: 80px; color: #606266; }
.welcome h2 { color: #303133; }
.suggest { margin-top: 20px; display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; }
.sug { cursor: pointer; padding: 6px 12px; }

.msg { display: flex; gap: 12px; margin-bottom: 20px; }
.msg.user { flex-direction: row-reverse; }
.msg-body { max-width: 75%; }
.msg.user .msg-body { text-align: right; }
.ava-user { background: #409eff; color: #fff; }
.ava-assistant { background: #67c23a; color: #fff; }
.msg-content {
  background: #fff;
  padding: 12px 16px;
  border-radius: 10px;
  display: inline-block;
  text-align: left;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}
.msg.user .msg-content { background: #ecf5ff; }
.citations { margin-top: 8px; background: #f0f9eb; border-radius: 8px; padding: 10px; text-align: left; }
.cit-title { font-size: 12px; color: #67c23a; font-weight: 600; margin-bottom: 6px; }
.cit-item { font-size: 13px; color: #303133; cursor: pointer; padding: 3px 0; display: flex; gap: 6px; align-items: center; }
.cit-item:hover { color: #409eff; text-decoration: underline; }
.conf { margin-top: 6px; font-size: 12px; color: #909399; text-align: left; }

.chat-input {
  display: flex;
  gap: 10px;
  padding: 14px 40px 20px;
  background: #fff;
  border-top: 1px solid #e4e7ed;
  align-items: flex-end;
}
.send-btn { height: 56px; }
</style>

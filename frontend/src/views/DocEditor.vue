<template>
  <div class="editor-page">
    <div class="editor-toolbar">
      <div class="left">
        <el-button :icon="ArrowLeft" link @click="goBack">返回</el-button>
        <el-input v-model="title" placeholder="请输入标题" class="title-input" />
      </div>
      <div class="right">
        <el-select
          v-model="tags"
          multiple
          filterable
          allow-create
          default-first-option
          placeholder="添加标签（回车创建）"
          style="width: 260px"
          @focus="loadAllTags"
        >
          <el-option v-for="t in allTags" :key="t" :label="t" :value="t" />
        </el-select>
        <el-button :icon="View" @click="viewDoc">预览</el-button>
        <el-button type="primary" :icon="Check" :loading="saving" @click="save">保存</el-button>
      </div>
    </div>
    <div ref="editorRef" class="vditor-wrap"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, View, Check } from '@element-plus/icons-vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import { documentApi, tagApi } from '@/api'
import type { DocDetailVO } from '@/api/types'

const route = useRoute()
const router = useRouter()
const docId = Number(route.params.id)

const editorRef = ref<HTMLElement>()
let vditor: Vditor | null = null

const title = ref('')
const tags = ref<string[]>([])
const allTags = ref<string[]>([])
const saving = ref(false)
let currentDoc: DocDetailVO | null = null

async function loadAllTags() {
  if (allTags.value.length === 0) {
    allTags.value = await tagApi.all()
  }
}

async function load() {
  currentDoc = await documentApi.detail(docId)
  if (currentDoc.contentType !== 'ONLINE_MD') {
    ElMessage.warning('仅在线文档可编辑')
  }
  title.value = currentDoc.title
  tags.value = currentDoc.tags || []
  await nextTick()
  vditor = new Vditor(editorRef.value as HTMLElement, {
    height: Math.max(420, (editorRef.value?.clientHeight || 600) - 2),
    cache: { enable: false },
    mode: 'ir',
    toolbarConfig: { pin: true },
    preview: {
      hljs: { style: 'github' },
      math: { engine: 'KaTeX' }
    },
    after: () => {
      vditor?.setValue(currentDoc?.content || '')
    }
  })
}

async function save() {
  if (!title.value.trim()) return ElMessage.warning('标题不能为空')
  saving.value = true
  try {
    const content = vditor?.getValue() || ''
    await documentApi.update(docId, { title: title.value.trim(), content, tags: tags.value })
    ElMessage.success('已保存')
    // 关键修复：保存后直接跳转详情页，让目标页重新 mount 拿最新数据
    router.replace(`/documents/${docId}`)
  } finally {
    saving.value = false
  }
}

function viewDoc() {
  router.push(`/documents/${docId}`)
}
function goBack() {
  router.back()
}

onMounted(() => {
  loadAllTags()
  load()
})
onBeforeUnmount(() => {
  vditor?.destroy()
})
</script>

<style scoped>
.editor-page { height: 100%; display: flex; flex-direction: column; background: var(--kb-surface); }
.editor-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  border-bottom: 1px solid var(--kb-border);
  gap: 12px;
  flex-shrink: 0;
}
.editor-toolbar .left { display: flex; align-items: center; gap: 8px; flex: 1; }
.editor-toolbar .right { display: flex; align-items: center; gap: 10px; }
.title-input { max-width: 420px; }
.vditor-wrap { flex: 1; padding: 0; }
</style>

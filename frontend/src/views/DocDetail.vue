<template>
  <div class="detail-page page-container" v-loading="loading">
    <div class="detail-layout" v-if="doc">
      <div class="content-card">
        <div class="meta-top">
          <el-button :icon="ArrowLeft" link @click="goBack">返回</el-button>
          <span class="crumb" v-if="doc.spaceName">{{ doc.spaceName }} / {{ doc.directoryName || '未分类' }}</span>
        </div>
        <h1 class="doc-title">{{ doc.title }}</h1>
        <div class="doc-meta">
          <span>👤 {{ doc.creatorName }}</span>
          <span>🕒 {{ doc.updateTime }}</span>
          <span>👁 {{ doc.browseCount }}</span>
          <el-tag v-for="t in doc.tags || []" :key="t" size="small" style="margin-left: 4px">{{ t }}</el-tag>
        </div>
        <div class="doc-content" v-html="html"></div>
      </div>

      <div class="side-card">
        <el-card shadow="never">
          <template #header>操作</template>
          <div class="side-actions">
            <el-button
              v-if="doc.contentType === 'ONLINE_MD'"
              type="primary"
              :icon="Edit"
              @click="$router.push(`/documents/${doc.id}/edit`)"
            >编辑文档</el-button>
            <el-button :icon="Download" @click="onDownload">下载</el-button>
            <el-button :icon="Refresh" @click="onReindex">重建索引</el-button>
          </div>
        </el-card>

        <el-card shadow="never" style="margin-top: 12px">
          <template #header>历史版本</template>
          <el-timeline>
            <el-timeline-item
              v-for="v in versions"
              :key="v.id"
              :timestamp="v.createTime"
              placement="top"
            >
              <el-link type="primary" @click="showVersion(v)">v{{ v.versionNo }} · {{ v.editorName }}</el-link>
            </el-timeline-item>
            <el-timeline-item v-if="versions.length === 0">暂无历史版本</el-timeline-item>
          </el-timeline>
        </el-card>
      </div>
    </div>

    <el-dialog v-model="verVisible" :title="`版本 v${activeVersion?.versionNo}`" width="700px" top="5vh">
      <div class="ver-content doc-content" v-html="verHtml"></div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Edit, Download, Refresh } from '@element-plus/icons-vue'
import { documentApi } from '@/api'
import { downloadFile } from '@/api/request'
import { renderMarkdown } from '@/utils/markdown'
import type { DocDetailVO, DocVersionVO } from '@/api/types'

const route = useRoute()
const docId = computed(() => Number(route.params.id))
const doc = ref<DocDetailVO | null>(null)
const versions = ref<DocVersionVO[]>([])
const loading = ref(false)

const html = computed(() => renderMarkdown(doc.value?.content || ''))

const verVisible = ref(false)
const activeVersion = ref<DocVersionVO | null>(null)
const verHtml = computed(() => renderMarkdown(activeVersion.value?.contentSnapshot || ''))

async function load() {
  loading.value = true
  try {
    doc.value = await documentApi.detail(docId.value)
    versions.value = await documentApi.versions(docId.value)
  } finally {
    loading.value = false
  }
}

// 关键修复：watch route 变化，每次进入页面都重新拉数据
watch(() => route.fullPath, load, { immediate: true })

function showVersion(v: DocVersionVO) {
  activeVersion.value = v
  verVisible.value = true
}

function onDownload() {
  if (!doc.value) return
  const ext = doc.value.fileType ? `.${doc.value.fileType}` : '.md'
  downloadFile(documentApi.downloadUrl(doc.value.id), doc.value.title + ext)
}

async function onReindex() {
  await documentApi.reindex(docId.value)
  ElMessage.success('已触发重建索引')
}

function goBack() {
  history.back()
}
</script>

<style scoped>
.detail-layout { display: flex; gap: 16px; }
.content-card { flex: 1; background: #fff; padding: 24px 32px; border-radius: 6px; min-height: calc(100vh - 80px); }
.meta-top { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.crumb { color: #909399; font-size: 13px; }
.doc-title { font-size: 26px; margin: 8px 0; }
.doc-meta { color: #909399; font-size: 13px; display: flex; gap: 16px; align-items: center; margin-bottom: 20px; padding-bottom: 14px; border-bottom: 1px solid #ebeef5; }
.side-card { width: 280px; flex-shrink: 0; }
.side-actions { display: flex; flex-direction: column; gap: 10px; }
.ver-content { max-height: 70vh; overflow-y: auto; }
</style>

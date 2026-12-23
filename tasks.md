# 企业智能知识库系统 — 任务分解（MVP 版）

> 版本：v1.0-MVP  
> 日期：2026-12-02  
> 单模块 Spring Boot + Vue 3，后端 8 个包、前端 8 个页面、9 张表、1 个 ES 索引。

---

## 0. 时间线（8 周）

```
Week 1: 基础设施 + 脚手架 + 认证体系
Week 2: 知识空间 + 目录 + 文档上传
Week 3: 在线编辑 + 版本 + MinIO + Tika 解析
Week 4: ES 配置 + 混合检索 + 前端搜索页
Week 5: Ollama/千帆接入 + Embedding + 向量检索
Week 6: RAG 完整链路 + Prompt 优化
Week 7: 权限过滤（ES 层）+ 前端全部页面 + 联调
Week 8: Bug 修复 + 性能调优 + 论文素材截图
```

---

## 1. Week 1 — 基础设施 + 认证（后端先跑起来）

| # | 任务 | 产出 |
|---|------|------|
| 1.1 | 后端 Spring Boot 单模块骨架 + pom.xml 依赖 | 编译通过 |
| 1.2 | docker-compose.yml 启动 MySQL + ES + MinIO + Ollama | 4 个容器 healthy |
| 1.3 | schema.sql（9 张表）+ 初始化数据（3 用户 + 2 空间） | 表建好，admin/owner/member 能登录 |
| 1.4 | ES kb_document_chunks 索引 + mapping 创建 | `/_cat/indices` 能看到 |
| 1.5 | application.yml 全配置（DS/ES/MinIO/Ollama/JWT） | 应用启动无报错 |
| 1.6 | Result.java + 全局异常处理 | 统一 JSON 响应 |
| 1.7 | JwtUtil + JwtAuthFilter + SecurityConfig | 登录返回 Token，其他接口拦截 |
| 1.8 | AuthController：login / logout / me | Postman 登录成功 |
| 1.9 | RoleEnum（ADMIN/OWNER/MEMBER 硬编码） | 不用自定义角色 |
| 1.10 | 前端 Vue 3 + Vite + EP 骨架 + Pinia + Axios 拦截器 | `npm run dev` 启动 |
| 1.11 | 前端 Login.vue + MainLayout.vue（顶栏 + 侧栏占位） | 登录后进入首页 |

---

## 2. Week 2 — 知识空间 + 目录 + 文档上传

| # | 任务 | 产出 |
|---|------|------|
| 2.1 | Space entity + mapper + service + controller | CRUD API |
| 2.2 | SpaceMember 管理（成员增删） | 指定成员可见的私有空间逻辑 |
| 2.3 | Directory entity + mapper + service | 目录树查询（递归） |
| 2.4 | DirectoryController：新建/重命名/删除 | 删除级联子目录 |
| 2.5 | MinioConfig + StorageService | 文件上传下载封装 |
| 2.6 | Document 实体 + DocVersion 实体 + Tag/DocTag | 版本简化快照 |
| 2.7 | DocumentController：multipart 上传接口 | 文件存 MinIO + MySQL 记录 |
| 2.8 | DocumentController：在线 Markdown 创建 | content_type = ONLINE_MD |
| 2.9 | 前端 SpaceList.vue + SpaceDetail.vue | 空间列表、详情（含目录树） |
| 2.10 | 前端 DirectoryTree.vue 组件 | 侧边栏树形导航 |
| 2.11 | 前端 DocList.vue + DocEditor.vue（Vditor 集成） | 上传 + 编辑 UI |

---

## 3. Week 3 — 解析 Pipeline + 版本 + 前端详情页

| # | 任务 | 产出 |
|---|------|------|
| 3.1 | Tika 依赖 + DocParsePipeline（@Async 异步） | 上传后自动触发解析 |
| 3.2 | 智能分块算法（按段落 + overlap） | chunk_count > 0 |
| 3.3 | DocParsePipeline 异常处理 + es_indexed 三态更新 | 失败能重试 |
| 3.4 | DocumentController：更新内容 → 自动建版本 | kb_doc_version 新增一条 |
| 3.5 | DocumentController：版本列表 + 恢复 | rollback 更新 content |
| 3.6 | DocumentController：下载原文件 | MinIO 预签名 URL 或流 |
| 3.7 | DocumentController：标签管理（增/删） | 最多 10 个 |
| 3.8 | 前端 DocDetail.vue（Markdown 渲染 + 面包屑 + 标签 + 浏览量 + Canvas 水印） | highlight.js 渲染 |
| 3.9 | 前端 DocEditor.vue：保存 → 自动建版本 + 调用 ES 重建 | Vditor 实时预览 |

---

## 4. Week 4 — ES 混合检索 + 权限过滤（核心技术）

| # | 任务 | 产出 |
|---|------|------|
| 4.1 | Elasticsearch Java Client 配置（新版 co.elastic.clients） | Bean 注入成功 |
| 4.2 | EsIndexService：批量写入 chunks | bulk API |
| 4.3 | BM25 multiMatchSearch：标题/正文/标签，IK 分词，标题 boost 3x | ES 直接调通 |
| 4.4 | PermissionService：getAccessibleDocIds（Caffeine 缓存 5min） | Admin → 全量，其他 → 按 visibility + member |
| 4.5 | SearchService：BM25 + 向量 + 融合（normalize + 加权） | 返回融合后的排序结果 |
| 4.6 | SearchService：search() 入口注入 permissionService.getAccessibleDocIds() | ES terms filter 生效 |
| 4.7 | 前端 SearchBar.vue + SearchResult.vue（高亮 + 筛选 + 分页） | `<span class="hl">` 渲染 |
| 4.8 | 前端 DocHighlight.vue：snippet 截断 + 高亮 | 搜索结果列表显示片段 |

---

## 5. Week 5 — AI 接入：Embedding + 向量检索

| # | 任务 | 产出 |
|---|------|------|
| 5.1 | Ollama Docker 拉取 bge-large + qwen2.5 模型 | `ollama list` 能看到两个模型 |
| 5.2 | AiEmbeddingService 接口 + Ollama 实现 | `/api/embeddings` 调通 |
| 5.3 | EsIndexService 升级：写入 chunk 前先 embed 存 embedding 字段 | dense_vector 字段有值 |
| 5.4 | SearchService：新增 knnSearch 方法（ES kNN API） | 向量相似度排序 |
| 5.5 | SearchService：融合排序（BM25_W=0.6, VEC_W=0.4） | 混合检索完整跑通 |
| 5.6 | 前端：用真实数据测试搜索 | 10 条关键词 + 10 条语义 query |

---

## 6. Week 6 — RAG 完整链路

| # | 任务 | 产出 |
|---|------|------|
| 6.1 | AiLlmService 接口 + Ollama 实现（format=json） | Ollama 返回 JSON 格式 |
| 6.2 | RagPromptBuilder：读取 resources/prompts/rag-system-prompt.txt + 填充变量 | Prompt 组装完成 |
| 6.3 | ConversationService：会话 CRUD + 消息保存 | kb_rag_conversation / kb_rag_message |
| 6.4 | RagService：完整 ask() 方法（检索 → 权限过滤 → 知识不足兜底 → Prompt → LLM → 解析 → 存消息） | 端到端返回 |
| 6.5 | RagAnswer：answer + citations + confidence + insufficient 字段 | 防幻觉：校验 citations 确实来自 top5 |
| 6.6 | RagController：conversations CRUD + ask 接口 | `/api/rag/conversations/{id}/ask` |
| 6.7 | 前端 RagChat.vue：会话侧栏 + 消息列表 + 提问输入框 + 答案引用卡片 | 点击 citation 跳转到对应文档 |
| 6.8 | 多轮对话：最近 6 轮历史进 Prompt | 追问能理解代词 |

---

## 7. Week 7 — 权限全链路 + 前端收尾 + 联调

| # | 任务 | 产出 |
|---|------|------|
| 7.1 | PermissionService.canReadDoc / canEditDoc 实现 | 文档级权限判断 |
| 7.2 | DocumentController + SpaceController + SearchController 全加权限校验 | 无权限返回 403 |
| 7.3 | SearchService.RagService 权限过滤硬塞 doc_id terms filter | ES 返回空则前端提示 |
| 7.4 | Caffeine 缓存失效（写操作后调用 evictCache） | 新增成员后搜索立即生效 |
| 7.5 | 前端：UserController + UserList.vue（Admin 管理用户） | admin 能增删改用户 |
| 7.6 | 前端：空间成员管理弹窗 | Owner 能 add/remove member |
| 7.7 | 前端：MainLayout 菜单 + 路由守卫 + 权限隐藏按钮 | 不同角色看到不同菜单 |
| 7.8 | 前后端全量联调：登录 → 空间 → 上传 → 解析 → 搜索 → 问答 | 主链路完整跑通 |
| 7.9 | 越权测试：member 搜 owner 私有空间 → 返回空 | 拦截成功 |

---

## 8. Week 8 — Bug 修复 + 论文素材

| # | 任务 | 产出 |
|---|------|------|
| 8.1 | Bug 修复 + 回归测试 | 主链路稳定 |
| 8.2 | 性能优化：ES refresh_interval 改为 5s、Bulk 写入用 pipeline | 检索 P95 < 1s |
| 8.3 | 论文素材截图：架构图、ER 图、ES mapping、搜索高亮、RAG 问答 + 引用卡片 | 论文插图够用 |
| 8.4 | SpringDoc Swagger 启动后 `/swagger-ui.html` | API 文档可查看 |
| 8.5 | README.md：快速上手指南（docker-compose up → 初始化数据 → 访问前端） | 答辩时老师能快速跑起来 |
| 8.6 | 10 条测试 query + 10 条测试问答，录屏 | 答辩演示视频 |

---

## 9. 核心类清单（后端）

```
Auth/JWT
  ├── JwtUtil
  ├── JwtAuthFilter
  └── SecurityConfig

Service（核心 5 个）
  ├── PermissionService       ← 权限统一入口（getAccessibleDocIds + Caffeine）
  ├── DocParsePipeline        ← Tika + 分块 + Embedding + ES 写入（@Async）
  ├── StorageService          ← MinIO 封装
  ├── SearchService           ← BM25 + 向量 + 融合 + 权限过滤
  ├── RagService              ← 检索增强问答主流程
  └── HybridSearchService     ← 被 SearchService 和 RagService 共用

Controller（7 个）
  ├── AuthController
  ├── UserController
  ├── SpaceController
  ├── DirectoryController
  ├── DocumentController
  ├── SearchController
  └── RagController

AI 抽象
  ├── AiEmbeddingService      ← 接口
  ├── OllamaEmbeddingService  ← 实现
  ├── AiLlmService            ← 接口
  └── OllamaLlmService        ← 实现

ES 相关
  ├── EsConfig                ← Java Client Bean
  ├── EsIndexService          ← bulk 写入 + 查询封装
  └── (SearchService 内直接用)

其他
  ├── RagPromptBuilder        ← 读取模板 + 填变量
  ├── ConversationService     ← 会话/消息 CRUD
  └── GlobalExceptionHandler
```

---

> **MVP 任务分解结束** — 8 周足够，核心类就那 20 来个。

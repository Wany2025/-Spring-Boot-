# 企业智能知识库系统 — 技术设计（MVP 简化版）

> 版本：v1.0-MVP  
> 日期：2026-12-02  
> 前置文档：`PRD.md`  
> 定位：毕业设计 MVP，单模块 Spring Boot + Vue 3，砍掉一切非必须。

---

## 1. 技术选型（精简版）

### 1.1 后端

| 技术 | 版本 | 用途 |
|------|------|------|
| Java | 17 | LTS |
| Spring Boot | 3.2.x | 核心框架 |
| Spring Security + JWT | — | 认证授权 |
| MyBatis-Plus | 3.5.x | ORM + 分页 |
| MySQL | 8.0 | 结构化数据 |
| Elasticsearch | 8.12+ | BM25 + 向量检索混合召回 |
| MinIO | latest | 文档原文存储（S3 协议） |
| Apache Tika | 2.x | PDF/Word/PPT 解析 |
| Vditor（前端） | — | Markdown 编辑器（前端用，后端用 flexmark 序列化） |
| flexmark-java | latest | Java 侧 Markdown 解析 |
| Caffeine | latest | 本地内存缓存（替代 Redis） |
| Hutool | latest | 工具库 |
| SpringDoc OpenAPI | 2.x | API 文档 |

### 1.2 前端

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue 3 | 3.4+ | 前端框架 |
| Vite | 5.x | 构建 |
| TypeScript | 5.x | 类型安全 |
| Element Plus | 2.x | UI 组件库 |
| Vditor | latest | Markdown 编辑器 |
| Vue Router | 4.x | 路由 |
| Pinia | 2.x | 状态管理 |
| Axios | latest | HTTP |
| highlight.js | latest | 代码高亮 |

### 1.3 AI（必须二选一，都支持）

| 方式 | 推荐场景 | 说明 |
|------|----------|------|
| **Ollama 本地** | 电脑显卡还行 / 不想花钱 | 拉取 bge-large-zh（Embedding）+ qwen2.5（LLM），全部本地跑 |
| **百度千帆** | 想省事 / 有免费额度 | API Key 调用 ernie-4-turbo + bge-large-zh |
| **阿里通义 DashScope** | 类似千帆 | qwen-max + text-embedding-v2 |

> **MVP 建议先走 Ollama**，省得申请 API Key，demo 也更好演示。论文里可以提"支持多种 LLM 供应商，通过抽象层切换"。

### 1.4 基础设施

| 组件 | 端口 | 说明 |
|------|------|------|
| MySQL 8.0 | 3306 | docker-compose 起 |
| Elasticsearch 8.x | 9200 | docker-compose 起（注意 ES 8 默认安全模式要配置） |
| MinIO | 9000 / 9001 | docker-compose 起（9000 API，9001 Console） |
| Ollama（可选） | 11434 | 本地安装，或 docker-compose |

---

## 2. 架构设计

### 2.1 总体架构（极简 3 层）

```
┌─────────────────────────────────────────────┐
│          Vue 3 前端（Vite + EP）              │
│   ┌──────┬──────┬──────┬──────┬───────────┐ │
│   │ 登录 │ 空间 │ 文档 │ 搜索 │ RAG 问答  │ │
│   └──┬───┴──┬───┴──┬───┴──┬───┴────┬──────┘ │
└──────┼──────┼──────┼──────┼────────┼────────┘
       │ REST API（Axios）
       ▼
┌─────────────────────────────────────────────┐
│        Spring Boot 后端（单模块）              │
│                                              │
│  ┌───────┐ ┌───────┐ ┌───────┐ ┌──────────┐ │
│  │ Auth  │ Space  │ Doc    │ Search    │ │
│  │JWT/Sec│ CRUD   │ Upload │ Hybrid    │ │
│  │       │        │ Edit   │ + Perm    │ │
│  └───┬───┘ └───┬───┘ └───┬───┘ └────┬─────┘ │
│      │         │         │          │        │
│  ┌───┴─────────┴─────────┴──────────┴─────┐ │
│  │   PermissionService  ← 核心，给 ES 过滤 │ │
│  │   DocParsePipeline                       │ │
│  │   HybridSearchService                    │ │
│  │   RagService + RagPromptBuilder          │ │
│  │   AiService（Embedding + LLM 抽象）      │ │
│  └────────────────┬────────────────────────┘ │
└──────┬─────────────┬──────────────────┬──────┘
       │             │                  │
       ▼             ▼                  ▼
   MySQL 8.0     Elasticsearch 8.x   MinIO
   结构化数据    BM25 + kNN          文档原文
```

### 2.2 后端项目结构（单模块，扁平）

```
knowledge-base/
├── pom.xml
├── src/main/java/com/example/kb/
│   ├── KnowledgeBaseApplication.java    # 启动类
│   │
│   ├── config/                           # 配置类
│   │   ├── SecurityConfig.java           # Spring Security
│   │   ├── EsConfig.java                 # Elasticsearch Java Client
│   │   ├── MinioConfig.java              # MinIO Client
│   │   ├── MybatisPlusConfig.java        # MP 分页插件
│   │   ├── CaffeineConfig.java           # 本地缓存
│   │   ├── AsyncConfig.java              # 异步线程池（解析用）
│   │   └── CorsConfig.java               # 跨域
│   │
│   ├── common/                           # 公共
│   │   ├── Result.java                   # 统一响应
│   │   ├── exception/                    # 自定义异常
│   │   └── enums/RoleEnum.java           # ADMIN / OWNER / MEMBER
│   │
│   ├── entity/                           # 数据库实体（9 张表）
│   │   ├── User.java
│   │   ├── Space.java
│   │   ├── SpaceMember.java
│   │   ├── Directory.java
│   │   ├── Document.java
│   │   ├── DocVersion.java
│   │   ├── Tag.java
│   │   ├── DocTag.java
│   │   ├── RagConversation.java
│   │   └── RagMessage.java
│   │
│   ├── mapper/                           # MyBatis-Plus Mapper
│   │
│   ├── dto/                              # 请求/响应 DTO
│   │   ├── request/                      # SpaceCreateReq / DocUploadReq ...
│   │   └── response/                     # SpaceResp / DocDetailResp / SearchResp / RagAnswer ...
│   │
│   ├── controller/                       # REST API
│   │   ├── AuthController.java
│   │   ├── UserController.java
│   │   ├── SpaceController.java
│   │   ├── DirectoryController.java
│   │   ├── DocumentController.java
│   │   ├── SearchController.java
│   │   └── RagController.java
│   │
│   ├── service/                          # 业务层
│   │   ├── AuthService.java
│   │   ├── SpaceService.java
│   │   ├── DirectoryService.java
│   │   ├── DocumentService.java
│   │   ├── PermissionService.java        # ⭐ 核心：权限判定 + getAccessibleDocIds
│   │   ├── SearchService.java            # ⭐ BM25 + 向量 + 融合 + 权限过滤
│   │   ├── RagService.java               # ⭐ 检索增强问答
│   │   ├── DocParsePipeline.java         # ⭐ 解析 + 分块 + 向量化 + ES 写入
│   │   └── StorageService.java           # MinIO 封装
│   │
│   ├── ai/                               # AI 服务抽象（MVP 版简单点）
│   │   ├── AiEmbeddingService.java       # 接口 + Ollama/千帆实现二选一
│   │   ├── AiLlmService.java             # 接口 + Ollama/千帆实现二选一
│   │   └── ollama/OllamaClient.java      # 或 qianfan/QianfanClient.java
│   │
│   ├── security/
│   │   ├── JwtUtil.java
│   │   └── JwtAuthFilter.java
│   │
│   └── exception/GlobalExceptionHandler.java
│
└── src/main/resources/
    ├── application.yml
    ├── application-dev.yml
    ├── schema.sql                         # 建表脚本（自动初始化）
    ├── es-mapping.json                   # ES 索引 mapping
    └── prompts/
        └── rag-system-prompt.txt          # RAG 系统提示词
```

### 2.3 前端项目结构（扁平）

```
knowledge-base-web/
├── package.json
├── vite.config.ts
├── tsconfig.json
└── src/
    ├── main.ts
    ├── App.vue
    ├── router/index.ts
    ├── stores/user.ts
    ├── api/request.ts          # Axios 实例 + Token 拦截器
    ├── api/auth.ts
    ├── api/space.ts
    ├── api/document.ts
    ├── api/search.ts
    ├── api/rag.ts
    ├── layout/MainLayout.vue  # 顶部导航 + 侧边栏目录树
    ├── views/login/Login.vue
    ├── views/space/SpaceList.vue
    ├── views/space/SpaceDetail.vue
    ├── views/document/DocList.vue
    ├── views/document/DocDetail.vue
    ├── views/document/DocEditor.vue   # Vditor 编辑页
    ├── views/search/SearchResult.vue
    ├── views/rag/RagChat.vue
    ├── components/DirectoryTree.vue
    ├── components/DocHighlight.vue
    └── utils/watermark.ts
```

---

## 3. 数据库设计（精简 9 张表）

### 3.1 ER 关系

```
sys_user ──┬──> kb_space (owner_id)
           │       │
           │       ├──> kb_space_member (space_id, user_id)
           │       └──> kb_directory
           │               │
           │               └──> kb_document
           │                       │
           │                       ├──> kb_doc_version
           │                       └──> kb_doc_tag ──> kb_tag
           │
           └──> kb_rag_conversation ──> kb_rag_message
```

### 3.2 表结构

#### sys_user — 用户（简化，不搞部门表了）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK AUTO_INCREMENT | |
| username | VARCHAR(50) UNIQUE NOT NULL | 登录账号 |
| password | VARCHAR(100) NOT NULL | BCrypt |
| real_name | VARCHAR(50) NOT NULL | 真实姓名 |
| email | VARCHAR(100) | |
| avatar | VARCHAR(255) | |
| role | VARCHAR(20) NOT NULL | ADMIN / OWNER / MEMBER |
| status | TINYINT NOT NULL DEFAULT 1 | 1启用 0禁用 |
| create_time | DATETIME NOT NULL | |
| update_time | DATETIME NOT NULL | |

#### kb_space — 知识空间

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| name | VARCHAR(200) NOT NULL | |
| description | TEXT | |
| visibility | TINYINT NOT NULL DEFAULT 1 | 1私有 2部门内(简化为仅owner+成员) 3公开 |
| owner_id | BIGINT NOT NULL | FK → sys_user.id |
| create_time | DATETIME NOT NULL | |
| update_time | DATETIME NOT NULL | |

#### kb_space_member — 空间成员

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| space_id | BIGINT NOT NULL | |
| user_id | BIGINT NOT NULL | |
| UNIQUE KEY | (space_id, user_id) | |

#### kb_directory — 目录

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| space_id | BIGINT NOT NULL | |
| parent_id | BIGINT NOT NULL DEFAULT 0 | 0=空间根 |
| name | VARCHAR(200) NOT NULL | |
| sort_order | INT NOT NULL DEFAULT 0 | |
| create_time | DATETIME NOT NULL | |
| update_time | DATETIME NOT NULL | |

#### kb_document — 文档

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| space_id | BIGINT NOT NULL | |
| directory_id | BIGINT NOT NULL | |
| title | VARCHAR(300) NOT NULL | |
| file_name | VARCHAR(300) | 原始文件名（上传的有，在线编辑的为空） |
| file_type | VARCHAR(20) | pdf/docx/md/txt |
| storage_key | VARCHAR(500) | MinIO 路径 |
| content_type | VARCHAR(20) NOT NULL | UPLOADED / ONLINE_MD |
| content | MEDIUMTEXT | 当前 Markdown / 纯文本正文 |
| chunk_count | INT DEFAULT 0 | ES 分块数 |
| es_indexed | TINYINT DEFAULT 0 | 0未索引 1已索引 2失败 |
| browse_count | INT DEFAULT 0 | |
| creator_id | BIGINT NOT NULL | |
| create_time | DATETIME NOT NULL | |
| update_time | DATETIME NOT NULL | |

#### kb_doc_version — 文档版本（简化：只存快照，不存 diff）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| doc_id | BIGINT NOT NULL | |
| version_no | INT NOT NULL | 版本号自增 |
| title_snapshot | VARCHAR(300) NOT NULL | |
| content_snapshot | MEDIUMTEXT | |
| editor_id | BIGINT | |
| create_time | DATETIME NOT NULL | |

#### kb_tag — 标签

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| name | VARCHAR(50) UNIQUE NOT NULL | |

#### kb_doc_tag — 文档标签关联

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| doc_id | BIGINT NOT NULL | |
| tag_id | BIGINT NOT NULL | |

#### kb_rag_conversation + kb_rag_message — RAG 对话

**kb_rag_conversation**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| user_id | BIGINT NOT NULL | |
| title | VARCHAR(200) | |
| create_time | DATETIME NOT NULL | |
| update_time | DATETIME NOT NULL | |

**kb_rag_message**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| conversation_id | BIGINT NOT NULL | |
| role | VARCHAR(10) NOT NULL | USER / ASSISTANT |
| content | MEDIUMTEXT NOT NULL | |
| citations | JSON | LLM 返回的引用数组 |
| confidence | DECIMAL(3,2) | |
| create_time | DATETIME NOT NULL | |

---

## 4. Elasticsearch 索引（精简 1 个）

### kb_document_chunks

```json
PUT kb_document_chunks
{
  "settings": {
    "number_of_shards": 1,
    "number_of_replicas": 0,
    "analysis": {
      "analyzer": {
        "ik_smart":     { "type": "custom", "tokenizer": "ik_smart" },
        "ik_max_word":  { "type": "custom", "tokenizer": "ik_max_word" }
      }
    }
  },
  "mappings": {
    "properties": {
      "chunk_id":    { "type": "keyword" },
      "doc_id":      { "type": "keyword" },
      "space_id":    { "type": "keyword" },
      "title":       { "type": "text", "analyzer": "ik_max_word",
                      "search_analyzer": "ik_smart", "boost": 3.0 },
      "chunk_index": { "type": "integer" },
      "chunk_text":  { "type": "text", "analyzer": "ik_max_word",
                      "search_analyzer": "ik_smart" },
      "tags":        { "type": "keyword" },
      "update_time": { "type": "date", "format": "yyyy-MM-dd HH:mm:ss" },
      "embedding":   {
        "type": "dense_vector",
        "dims": 1024,
        "index": true,
        "similarity": "cosine"
      }
    }
  }
}
```

> **注意**：`dims` 对应 Embedding 模型输出维度。bge-large-zh 是 1024，text-embedding-3-small 是 1536。如果用 bge-small-zh 就是 512。

### ES + 权限过滤查询模板

```json
POST kb_document_chunks/_search
{
  "size": 20,
  "query": {
    "bool": {
      "should": [
        { "multi_match": { "query": "年假", "fields": ["title^3", "chunk_text"] } },
        { "knn": { "field": "embedding", "query_vector": [...], "k": 10, "num_candidates": 50 } }
      ],
      "filter": [ { "terms": { "doc_id": ["1", "2", "5", "..."] } } ],
      "minimum_should_match": 1
    }
  },
  "highlight": {
    "fields": {
      "title": {},
      "chunk_text": { "fragment_size": 150, "number_of_fragments": 2 }
    }
  }
}
```

---

## 5. 核心实现（只写 MVP 版）

### 5.1 PermissionService — 权限统一入口

```java
@Service
public class PermissionService {

    // Caffeine 本地缓存：key="doc_ids:"+userId, 5min 过期
    private final Cache<Long, Set<String>> accessibleDocIdsCache = Caffeine.newBuilder()
        .expireAfterWrite(5, TimeUnit.MINUTES)
        .build();

    /**
     * 获取用户可访问的所有文档 ID（给 ES 检索用）
     */
    public Set<String> getAccessibleDocIds(Long userId) {
        return accessibleDocIdsCache.get(userId, this::loadAccessibleDocIds);
    }

    private Set<String> loadAccessibleDocIds(Long userId) {
        Set<String> result = new HashSet<>();

        if (isAdmin(userId)) {
            // Admin 能看全部
            documentMapper.selectList(null)
                .forEach(d -> result.add(String.valueOf(d.getId())));
            return result;
        }

        // 1. 公开空间的文档
        List<Document> publicDocs = documentMapper.selectDocsByVisibility(3);
        publicDocs.forEach(d -> result.add(String.valueOf(d.getId())));

        // 2. 用户所在私有空间（owner 或 member）
        List<Space> mySpaces = spaceMapper.selectMySpaces(userId);
        List<Document> spaceDocs = documentMapper.selectDocsBySpaceIds(
            mySpaces.stream().map(Space::getId).toList()
        );
        spaceDocs.forEach(d -> result.add(String.valueOf(d.getId())));

        return result;
    }

    /**
     * 单个文档权限检查
     */
    public boolean canReadDoc(Long userId, Long docId) {
        return getAccessibleDocIds(userId).contains(String.valueOf(docId));
    }

    /**
     * 缓存失效（写操作后调用）
     */
    public void evictCache(Long userId) {
        accessibleDocIdsCache.invalidate(userId);
    }
}
```

### 5.2 DocParsePipeline — 上传后自动解析

```java
@Component
public class DocParsePipeline {

    @Async("parseExecutor")  // 异步线程池
    public void processAsync(Long docId, MinioFile file) {
        // 1. 下载文件到临时流
        try (InputStream is = storageService.download(file.getStorageKey())) {

            // 2. Tika 提取正文
            String plainText = new Tika().parseToString(is);

            // 3. 智能分块（chunk_size=500, overlap=100）
            List<TextChunk> chunks = smartChunk(plainText, 500, 100);

            // 4. 向量化（并发批量）
            List<String> texts = chunks.stream().map(TextChunk::getText).toList();
            List<float[]> vectors = embeddingService.embedBatch(texts);
            for (int i = 0; i < chunks.size(); i++) {
                chunks.get(i).setEmbedding(vectors.get(i));
            }

            // 5. 写 ES
            esService.bulkIndexChunks(docId, chunks);

            // 6. 更新 MySQL
            documentMapper.updateIndexed(docId, 1, chunks.size());

        } catch (Exception e) {
            log.error("文档解析失败 docId={}", docId, e);
            documentMapper.updateIndexed(docId, 2, 0);
        }
    }

    private List<TextChunk> smartChunk(String text, int size, int overlap) {
        String[] paragraphs = text.split("\n\n+");
        List<TextChunk> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int idx = 0;

        for (String para : paragraphs) {
            if (current.length() + para.length() > size * 2 && current.length() > 0) {
                result.add(new TextChunk(idx++, current.toString()));
                current = new StringBuilder(
                    current.substring(Math.max(0, current.length() - overlap))
                );
            }
            current.append(para).append("\n\n");
        }
        if (current.length() > 0) result.add(new TextChunk(idx, current.toString()));
        return result;
    }
}
```

### 5.3 SearchService — 混合检索 + 权限过滤

```java
@Service
public class SearchService {

    private static final double BM25_W = 0.6;
    private static final double VEC_W  = 0.4;
    private static final int TOP_N = 20;

    public SearchResponse search(String query, Long userId) {
        // 1. 拿权限（缓存命中）
        Set<String> docIds = permissionService.getAccessibleDocIds(userId);

        // 2. BM25
        List<EsHit> bm25Hits = esSearch.multiMatchSearch(query, docIds, 200);
        Map<String, Double> bm25Norm = normalize(bm25Hits);

        // 3. 向量
        float[] qVec = embeddingService.embed(query);
        List<EsHit> vecHits = esSearch.knnSearch(qVec, docIds, 200);
        Map<String, Double> vecNorm = normalize(vecHits);

        // 4. 融合
        Map<String, Double> fused = new HashMap<>();
        bm25Norm.forEach((id, s) -> fused.merge(id, BM25_W * s, Double::sum));
        vecNorm.forEach((id, s) -> fused.merge(id, VEC_W * s, Double::sum));

        // 5. 排序取 TopN
        List<SearchItem> items = fused.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .limit(TOP_N)
            .map(e -> buildItem(e.getKey(), e.getValue()))
            .toList();

        return new SearchResponse(items.size(), items);
    }
}
```

### 5.4 RagService — RAG 问答

```java
@Service
public class RagService {

    public RagAnswer ask(Long conversationId, String question, Long userId) {
        // 1. 权限 + 混合检索拿 Top 5 片段
        Set<String> docIds = permissionService.getAccessibleDocIds(userId);
        List<TextChunk> top5 = hybridSearch.retrieveTop5(question, docIds);

        // 2. 知识不足兜底
        if (top5.isEmpty() || top5.get(0).getScore() < 0.3) {
            saveMessage(conversationId, "USER", question, null);
            RagAnswer ans = RagAnswer.insufficient("知识库暂无相关内容，建议换个问法或上传相关文档。");
            saveMessage(conversationId, "ASSISTANT", ans.getAnswer(), null);
            return ans;
        }

        // 3. 构建 Prompt
        List<String> history = getRecentHistory(conversationId, 6); // 最近 6 轮
        String prompt = ragPromptBuilder.build(question, top5, history);

        // 4. 调 LLM
        String llmJson = llmService.generate(prompt);

        // 5. 解析 JSON → RagAnswer
        RagAnswer answer = RagAnswer.parse(llmJson);

        // 6. 校验引用片段确实来自 top5（防 LLM 幻觉）
        answer.filterCitations(top5);

        // 7. 存消息
        saveMessage(conversationId, "USER", question, null);
        saveMessage(conversationId, "ASSISTANT", answer.getAnswer(), answer.getCitations());

        return answer;
    }
}
```

### 5.5 RAG Prompt 模板（resources/prompts/rag-system-prompt.txt）

```
你是企业知识库智能助手，必须严格遵守以下规则：

1. 仅基于提供的【参考资料】回答，禁止凭空编造
2. 如果参考资料不足以回答，直接回复"知识不足"
3. 回答中必须用 [来源1][来源2] 标注引用位置
4. 参考资料标题格式：[片段N] 来自《文档标题》

【参考资料】
{context}

【对话历史】
{history}

【当前问题】
{question}

请严格按以下 JSON 格式输出（不要输出其他内容）：
{{
  "answer": "你的回答，引用处用 [来源N] 标注",
  "citations": [
    {{
      "doc_id": "文档ID",
      "doc_title": "文档标题",
      "chunk_index": 片段序号,
      "quote": "被引用的原文片段"
    }}
  ],
  "confidence": 0.0~1.0的置信度
}}
```

### 5.6 Ollama Embedding + LLM 实现（MVP 最简单方案）

```java
@Service
public class OllamaEmbeddingService implements AiEmbeddingService {

    @Value("${ollama.base-url:http://localhost:11434}")
    private String baseUrl;

    @Value("${ollama.embedding-model:bge-large}")
    private String model;

    @Override
    public float[] embed(String text) {
        String json = RestClient.create(baseUrl)
            .post().uri("/api/embeddings")
            .body(Map.of("model", model, "prompt", text))
            .retrieve().body(String.class);
        // 解析 response.embedding 数组
        return parseEmbedding(json);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        // 并发调用
        return texts.parallelStream().map(this::embed).toList();
    }
}

@Service
public class OllamaLlmService implements AiLlmService {

    @Value("${ollama.base-url:http://localhost:11434}")
    private String baseUrl;

    @Value("${ollama.llm-model:qwen2.5:7b}")
    private String model;

    @Override
    public String generate(String prompt) {
        String json = RestClient.create(baseUrl)
            .post().uri("/api/generate")
            .body(Map.of("model", model, "prompt", prompt, "stream", false,
                        "format", "json"))  // 告诉 Ollama 输出 JSON
            .retrieve().body(String.class);
        return JsonPath.read(json, "$.response");
    }
}
```

---

## 6. API 清单（MVP 版）

| 模块 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 认证 | POST | `/api/auth/login` | 登录返回 JWT |
| | POST | `/api/auth/logout` | |
| | GET | `/api/auth/me` | 当前用户信息 |
| 用户 | GET | `/api/users` | Admin 列表 |
| | POST | `/api/users` | Admin 新增 |
| | PUT | `/api/users/{id}` | Admin 修改 |
| | DELETE | `/api/users/{id}` | Admin 删除 |
| 空间 | GET | `/api/spaces` | 我的空间列表 |
| | POST | `/api/spaces` | 创建 |
| | GET | `/api/spaces/{id}` | 详情（含目录树） |
| | PUT | `/api/spaces/{id}` | 修改 |
| | DELETE | `/api/spaces/{id}` | 删除 |
| | GET | `/api/spaces/{id}/members` | 成员列表 |
| | POST | `/api/spaces/{id}/members` | 添加成员 |
| | DELETE | `/api/spaces/{id}/members/{userId}` | 移除 |
| 目录 | POST | `/api/dirs` | 新建（body: space_id, parent_id, name） |
| | PUT | `/api/dirs/{id}` | 重命名 |
| | DELETE | `/api/dirs/{id}` | 删除级联 |
| 文档 | POST | `/api/docs/upload` | multipart 上传 |
| | POST | `/api/docs/create` | 新建 Markdown（body: title, dir_id, content） |
| | GET | `/api/docs/{id}` | 详情（含正文） |
| | PUT | `/api/docs/{id}` | 更新内容（自动建版本） |
| | GET | `/api/docs/{id}/versions` | 版本列表 |
| | POST | `/api/docs/{id}/versions/{vId}/rollback` | 恢复版本 |
| | POST | `/api/docs/{id}/download` | 下载原文件 |
| 搜索 | GET | `/api/search?q=xxx&spaceId=&type=` | 混合检索 + 权限过滤 + 高亮 |
| RAG | GET | `/api/rag/conversations` | 我的会话列表 |
| | POST | `/api/rag/conversations` | 新建会话 |
| | DELETE | `/api/rag/conversations/{id}` | 删除会话 |
| | GET | `/api/rag/conversations/{id}/messages` | 消息历史 |
| | POST | `/api/rag/conversations/{id}/ask` | 发送问题 → 返回答案 |

### RAG ask 响应示例

```json
{
  "code": 0,
  "data": {
    "answer": "公司年假规定，工作满1年不满10年的，年休假5天 [来源1]...",
    "confidence": 0.91,
    "insufficient": false,
    "citations": [
      {
        "docId": 123,
        "docTitle": "员工手册 v2.1",
        "chunkIndex": 3,
        "quote": "职工累计工作已满1年不满10年的，年休假5天"
      }
    ]
  }
}
```

---

## 7. 配置文件示例

### application.yml

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/kb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
    username: root
    password: root
    driver-class-name: com.mysql.cj.jdbc.Driver
  servlet:
    multipart:
      max-file-size: 50MB

# Elasticsearch
elasticsearch:
  uris: http://localhost:9200
  username: elastic
  password: changeme

# MinIO
minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin
  bucket: knowledge-docs

# Ollama
ollama:
  base-url: http://localhost:11434
  embedding-model: bge-large
  llm-model: qwen2.5:7b

# JWT
jwt:
  secret: "your-256-bit-secret-key-here-at-least-32-chars!!!"
  expiry-seconds: 7200

# 文档分块
chunk:
  size: 500
  overlap: 100
```

### docker-compose.yml

```yaml
version: '3.8'
services:
  mysql:
    image: mysql:8.0
    container_name: kb-mysql
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: kb
      TZ: Asia/Shanghai
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql

  elasticsearch:
    image: docker.elastic.co/elasticsearch/elasticsearch:8.12.0
    container_name: kb-es
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
      - "ES_JAVA_OPTS=-Xms512m -Xmx1g"
    ports:
      - "9200:9200"

  minio:
    image: minio/minio
    container_name: kb-minio
    command: server /data --console-address ":9001"
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    ports:
      - "9000:9000"
      - "9001:9001"
    volumes:
      - minio_data:/data

  ollama:
    image: ollama/ollama
    container_name: kb-ollama
    ports:
      - "11434:11434"
    volumes:
      - ollama_data:/root/.ollama

volumes:
  mysql_data:
  minio_data:
  ollama_data:
```

---

## 8. 安全设计（MVP 简化）

### 8.1 JWT 认证流程

```
登录 → 返回 access_token (2h有效)
请求 Header: Authorization: Bearer <token>
后端 JwtAuthFilter 校验签名 → 解析 userId + role → 放入 SecurityContext
```

### 8.2 防越权三层（MVP 简化版）

```
① Controller 层：@PreAuthorize("hasRole('ADMIN')") 或 if-else
② Service 层：关键操作前 permissionService.canReadDoc(userId, docId)
③ ES 层：SearchService/RagService 的 ES 查询硬塞 doc_id terms filter
```

### 8.3 水印（MVP 简化版）

前端页面渲染完成后注入一个半透明的 Canvas 水印层（用户名 + IP + 时间），不搞后端 PDF 水印了（那个复杂）。

---

> **MVP 技术设计结束** — 单模块、9 张表、扁平代码结构，论文写起来也清爽。

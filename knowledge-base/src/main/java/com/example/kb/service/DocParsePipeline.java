package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.kb.ai.EmbeddingService;
import com.example.kb.config.properties.ChunkProperties;
import com.example.kb.entity.Document;
import com.example.kb.es.EsChunkDoc;
import com.example.kb.mapper.DocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 文档解析管道服务
 * 负责文档的解析、分片、向量化及索引到Elasticsearch
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocParsePipeline {

    // 日期时间格式化器，用于格式化更新时间
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");



    // 依赖注入的各个服务组件
    private final DocumentMapper documentMapper;      // 文档数据访问层
    private final StorageService storageService;      // 存储服务
    private final EmbeddingService embeddingService;  // 向量化服务
    private final ElasticsearchService elasticsearchService;  // Elasticsearch服务
    private final ChunkProperties chunkProperties;   // 分片配置属性
    private final TagService tagService;            // 标签服务

    /**
     * 异步索引文档方法
     * @param docId 文档ID
     */
    @Async("docParseExecutor")
    public void indexDocument(Long docId) {
        // 查询文档
        Document doc = documentMapper.selectById(docId);
        if (doc == null) return;
        try {
            // 提取文档文本
            String text = extractText(doc);
            if (text == null || text.isBlank()) {
                // 只更新索引状态字段，不能用整个 Document 回写，否则会覆盖用户刚保存的标题/正文
                updateIndexStatus(docId, null, 2);
                return;
            }
            // 文本分片
            List<String> chunks = chunkText(text);

            // 数据格式为：["分片1", "分片2", "分片3", ...]
            List<EsChunkDoc> docs = new ArrayList<>(chunks.size());

            // 获取文档标签
            // 数据格式为：["标签1", "标签2", "标签3", ...]
            List<String> tags = tagService.getTagNamesByDocId(docId);


            // 格式化更新时间
            String updateTime = doc.getUpdateTime() != null ? doc.getUpdateTime().format(FMT) : null;
            // 构建文档分片数据
            for (int i = 0; i < chunks.size(); i++) {

                //chunkText 格式为："《文档标题》\n分片内容1\n分片内容2\n分片内容3 ...]
                // 例如："《文档标题》\n分片内容1\n分片内容2\n分片内容3"
                String chunkText = "《" + doc.getTitle() + "》\n" + chunks.get(i);

                //embedding 格式为：[float1, float2, float3, ...]
                // 例如：[0.123456, 0.684, ...]
                float[] emb = embeddingService.embed(chunkText);
                docs.add(new EsChunkDoc(
                        doc.getId() + "_" + i,
                        String.valueOf(doc.getId()),
                        String.valueOf(doc.getSpaceId()),
                        doc.getTitle(),
                        i,
                        chunks.get(i),
                        tags,
                        String.valueOf(doc.getCreatorId()),
                        updateTime,
                        emb));
            }
            // 删除已存在的索引并重新索引
            elasticsearchService.deleteByDocId(docId);
            elasticsearchService.indexChunks(docs);

            // 只更新索引状态字段，避免把异步线程开始时读到的旧标题/正文写回数据库
            updateIndexStatus(docId, docs.size(), 1);
            log.info("文档 {} 索引完成，分片数 {}", docId, docs.size());
        } catch (Exception e) {
            log.error("文档 {} 索引失败", docId, e);
            updateIndexStatus(docId, null, 2);
        }
    }

    /**
     * 仅更新索引状态相关字段。
     * 异步任务里持有的 Document 是任务开始时的快照，如果整对象 updateById，
     * 会把这期间用户保存的新标题、新正文、浏览数等一起覆盖回旧值。
     */
    private void updateIndexStatus(Long docId, Integer chunkCount, int esIndexed) {
        LambdaUpdateWrapper<Document> wrapper = new LambdaUpdateWrapper<Document>()
                .eq(Document::getId, docId)
                .set(Document::getEsIndexed, esIndexed);
        if (chunkCount != null) {
            wrapper.set(Document::getChunkCount, chunkCount);
        }
        documentMapper.update(null, wrapper);
    }

    /**
     * 提取文档文本内容
     * @param doc 文档对象
     * @return 提取的文本内容
     * @throws Exception 可能抛出的异常
     *
     * 返回的数据格式类似于："这是一个文档的文本内容"
     */
    private String extractText(Document doc) throws Exception {
        // 如果是在线Markdown文档，直接返回内容
        if ("ONLINE_MD".equals(doc.getContentType())) {
            return doc.getContent();
        }
        // 使用Apache Tika解析文档
        try (InputStream is = storageService.download(doc.getStorageKey())) {
            AutoDetectParser parser = new AutoDetectParser();
            BodyContentHandler handler = new BodyContentHandler(-1);
            parser.parse(is, handler, new Metadata(), new ParseContext());
            return handler.toString();
        }
    }

    /**
     * 文本分片处理
     * @param text 原始文本
     * @return 分片后的文本列表
     *
     * 返回数据格式为：["分片1", "分片2", "分片3", ...]
     */
    private List<String> chunkText(String text) {
        // 获取分片配置参数
        int size = chunkProperties.getSize();
        int overlap = chunkProperties.getOverlap();
        int minSize = chunkProperties.getMinSize();
        List<String> chunks = new ArrayList<>();
        int start = 0;
        // 执行文本分片
        while (start < text.length()) {
            int end = Math.min(start + size, text.length());
            String chunk = text.substring(start, end).trim();
            if (chunk.length() >= minSize) {
                chunks.add(chunk);
            }
            if (end >= text.length()) break;
            start = end - overlap;
        }
        // 处理特殊情况：文本长度小于最小分片大小
        if (chunks.isEmpty() && !text.isBlank()) {
            chunks.add(text.trim());
        }
        return chunks;
    }
}

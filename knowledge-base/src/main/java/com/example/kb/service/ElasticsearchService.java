package com.example.kb.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.kb.config.ElasticsearchIndexInitializer;
import com.example.kb.dto.ChunkHitVO;
import com.example.kb.es.EsChunkDoc;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ElasticsearchService {

    private final ElasticsearchClient client;

    public void indexChunks(List<EsChunkDoc> chunks) {
        if (chunks == null || chunks.isEmpty()) return;
        try {
            List<BulkOperation> ops = new ArrayList<>();
            for (EsChunkDoc c : chunks) {
                Map<String, Object> doc = new LinkedHashMap<>();
                doc.put("chunk_id", c.chunkId());
                doc.put("doc_id", c.docId());
                doc.put("space_id", c.spaceId());
                doc.put("title", c.title());
                doc.put("chunk_index", c.chunkIndex());
                doc.put("chunk_text", c.chunkText());
                doc.put("tags", c.tags());
                doc.put("creator_id", c.creatorId());
                doc.put("update_time", c.updateTime());
                doc.put("embedding", c.embedding());
                ops.add(BulkOperation.of(o -> o.index(i -> i
                        .index(ElasticsearchIndexInitializer.INDEX)
                        .id(c.chunkId())
                        .document(doc))));
            }
            BulkResponse resp = client.bulk(b -> b.operations(ops));
            if (resp.errors()) {
                resp.items().stream().filter(i -> i.error() != null)
                        .forEach(i -> log.error("ES 索引错误: {}", i.error().reason()));
            }
        } catch (Exception e) {
            log.error("ES 批量索引失败: {}", e.getMessage());
            throw new IllegalStateException("ES 索引失败: " + e.getMessage(), e);
        }
    }

    public void deleteByDocId(Long docId) {
        try {
            client.deleteByQuery(d -> d
                    .index(ElasticsearchIndexInitializer.INDEX)
                    .query(q -> q.term(t -> t.field("doc_id").value(FieldValue.of(String.valueOf(docId))))));
        } catch (Exception e) {
            log.warn("ES 删除文档片段失败 docId={}: {}", docId, e.getMessage());
        }
    }


    //返回的数据结构类似于这样：
    //[
    //    {
    //        "chunk_id": "123",
    //        "doc_id": "456",
    //        "space_id": "789",
    //        "title": "文档标题",
    //        "chunk_index": 0,
    //        "chunk_text": "文档内容",
    //        "tags": ["标签1", "标签2"],
    //        "creator_id": "1001",
    //        "update_time": "2023-01-01T12:00:00Z"
    //    },
    //    ...
    //]
    public List<ChunkHitVO> bm25Search(String keyword, Set<Long> docIds, int size) {
        if (docIds == null || docIds.isEmpty()) return List.of();
        List<FieldValue> values = docIds.stream().map(id -> FieldValue.of(String.valueOf(id))).toList();
        try {
            SearchResponse<Map> resp = client.search(s -> s
                    .index(ElasticsearchIndexInitializer.INDEX)
                    .size(size)
                    .query(q -> q.bool(b -> b
                            .filter(f -> f.terms(t -> t.field("doc_id").terms(tm -> tm.value(values))))//过滤可访问的文档
                            .must(m -> m.multiMatch(mm -> mm
                                    .query(keyword)
                                    .fields(List.of("title^3", "chunk_text"))
                                    .analyzer("ik_smart"))))),
                    Map.class);
            return toHits(resp);
        } catch (Exception e) {
            log.warn("ES BM25 检索失败: {}", e.getMessage());
            return List.of();
        }
    }

    public List<ChunkHitVO> knnSearch(float[] vector, Set<Long> docIds, int size) {
        if (docIds == null || docIds.isEmpty()) return List.of();
        List<FieldValue> values = docIds.stream().map(id -> FieldValue.of(String.valueOf(id))).toList();
        List<Float> vec = new ArrayList<>(vector.length);
        for (float v : vector) vec.add(v);
        try {
            SearchResponse<Map> resp = client.search(s -> s
                    .index(ElasticsearchIndexInitializer.INDEX)
                    .size(size)
                    .knn(k -> k
                            .field("embedding")
                            .queryVector(vec)
                            .k(size)
                            .numCandidates(Math.min(size * 3, 1000))
                            .filter(f -> f.terms(t -> t.field("doc_id").terms(tm -> tm.value(values))))),
                    Map.class);
            return toHits(resp);
        } catch (Exception e) {
            log.warn("ES kNN 检索失败: {}", e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<ChunkHitVO> toHits(SearchResponse<Map> resp) {

        //上面的结构
        List<ChunkHitVO> result = new ArrayList<>();
        for (Hit<Map> hit : resp.hits().hits()) {
            Map<String, Object> src = hit.source();
            if (src == null) continue;
            ChunkHitVO vo = new ChunkHitVO();
            vo.setChunkId(str(src.get("chunk_id")));
            vo.setDocId(toLong(src.get("doc_id")));
            vo.setDocTitle(str(src.get("title")));
            vo.setSpaceId(toLong(src.get("space_id")));
            vo.setChunkIndex(toInt(src.get("chunk_index")));
            vo.setChunkText(str(src.get("chunk_text")));
            vo.setScore(hit.score() != null ? hit.score() : 0.0);
            result.add(vo);
        }
        return result;
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    private static Long toLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        try { return Long.parseLong(o.toString()); } catch (Exception e) { return null; }
    }

    private static Integer toInt(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        try { return Integer.parseInt(o.toString()); } catch (Exception e) { return null; }
    }
}

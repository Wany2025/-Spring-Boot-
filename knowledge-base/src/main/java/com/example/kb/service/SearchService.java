package com.example.kb.service;

import com.example.kb.ai.EmbeddingService;
import com.example.kb.common.PageResult;
import com.example.kb.dto.ChunkHitVO;
import com.example.kb.dto.SearchHitVO;
import com.example.kb.dto.SearchRequest;
import com.example.kb.entity.Document;
import com.example.kb.mapper.DocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private static final double BM25_W = 0.6;
    private static final double VEC_W = 0.4;
    private static final int RAG_TOP_N = 20;

    private final ElasticsearchService elasticsearchService;
    private final EmbeddingService embeddingService;
    private final PermissionService permissionService;
    private final DocumentMapper documentMapper;

    public List<ChunkHitVO> retrieveChunks(String keyword, Set<Long> accessibleDocIds, int topN) {
        if (accessibleDocIds == null || accessibleDocIds.isEmpty()) {
            return List.of();
        }
        int fetch = Math.max(topN * 2, 30);     //至少检索30条，确保有足够多的候选

        //BM25检索出Hit
        List<ChunkHitVO> bm25 = elasticsearchService.bm25Search(keyword, accessibleDocIds, fetch);

        //KNN检索出Hit
        List<ChunkHitVO> vec = List.of();
        try {
            float[] vector = embeddingService.embed(keyword);
            vec = elasticsearchService.knnSearch(vector, accessibleDocIds, fetch);
        } catch (Exception e) {
            log.warn("向量检索失败，降级为纯 BM25: {}", e.getMessage());
        }


        //将List转换为Map，key为chunkId
        Map<String, ChunkHitVO> bmMap = bm25.stream().collect(Collectors.toMap(ChunkHitVO::getChunkId, c -> c, (a, b) -> a));
        Map<String, ChunkHitVO> vecMap = vec.stream().collect(Collectors.toMap(ChunkHitVO::getChunkId, c -> c, (a, b) -> a));


        //合并成一个并集，这里Hit已经合并了，都是分数后面再归一化，再写入
        Map<String, ChunkHitVO> all = new LinkedHashMap<>(bmMap);
        vecMap.forEach(all::putIfAbsent);    //putIfAbsent


        //归一化前置处理，先获取分数范围
        double[] bmRange = minMax(bm25);        //对应代码在110行
        double[] vecRange = minMax(vec);        //对应代码在110行

        List<ChunkHitVO> fused = new ArrayList<>();
        for (Map.Entry<String, ChunkHitVO> e : all.entrySet()) {
            ChunkHitVO c = e.getValue();

            //归一化，遍历合并了的Set,然后又风别计算来自不同索引方式的归一化分数
            double bmNorm = norm(bmMap.get(e.getKey()), bmRange);
            double vecNorm = norm(vecMap.get(e.getKey()), vecRange);

            //
            double combined = BM25_W * bmNorm + VEC_W * vecNorm;
            c.setScore(combined);
            fused.add(c);
        }
        fused.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));
        return fused.stream().limit(topN).collect(Collectors.toList());
    }

    public PageResult<SearchHitVO> search(SearchRequest req, Long userId, String role) {
        Set<Long> accessible = permissionService.getAccessibleDocIds(userId, role);
        if (accessible.isEmpty()) {
            return PageResult.of(List.of(), req.getPage(), req.getSize());
        }

        // 按空间筛选：如果指定了 spaceId，把可访问文档进一步限定在该空间内
        if (req.getSpaceId() != null) {
            List<Document> docsInSpace = documentMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Document>()
                            .in(Document::getId, accessible)
                            .eq(Document::getSpaceId, req.getSpaceId()));
            accessible = docsInSpace.stream().map(Document::getId).collect(Collectors.toSet());
            if (accessible.isEmpty()) {
                return PageResult.of(List.of(), req.getPage(), req.getSize());
            }
        }

        List<ChunkHitVO> bm25Only = elasticsearchService.bm25Search(req.getKeyword(), accessible, 100);
        Set<Long> matchedDocIds = bm25Only.stream().map(ChunkHitVO::getDocId).collect(Collectors.toSet());
        if (matchedDocIds.isEmpty()) {
            return PageResult.of(List.of(), req.getPage(), req.getSize());
        }

        List<ChunkHitVO> chunks = retrieveChunks(req.getKeyword(), accessible, 50);

        Map<Long, ChunkHitVO> bestByDoc = new LinkedHashMap<>();
        for (ChunkHitVO c : chunks) {
            if (!matchedDocIds.contains(c.getDocId())) continue;
            bestByDoc.merge(c.getDocId(), c, (a, b) -> a.getScore() >= b.getScore() ? a : b);
        }
        if (bestByDoc.isEmpty()) {
            Map<Long, ChunkHitVO> fallback = bm25Only.stream()
                    .filter(c -> matchedDocIds.contains(c.getDocId()))
                    .collect(Collectors.toMap(ChunkHitVO::getDocId, c -> c, (a, b) -> a.getScore() >= b.getScore() ? a : b, LinkedHashMap::new));
            bestByDoc.putAll(fallback);
        }
        if (bestByDoc.isEmpty()) {
            return PageResult.of(List.of(), req.getPage(), req.getSize());
        }

        List<Long> docIds = new ArrayList<>(bestByDoc.keySet());
        Map<Long, Document> docMap = documentMapper.selectBatchIds(docIds).stream()
                .collect(Collectors.toMap(Document::getId, d -> d, (a, b) -> a));

        List<SearchHitVO> hits = docIds.stream()
                .map(docMap::get)
                .filter(Objects::nonNull)
                .map(d -> {
                    SearchHitVO v = new SearchHitVO();
                    v.setDocId(d.getId());
                    v.setTitle(d.getTitle());
                    v.setSpaceId(d.getSpaceId());
                    v.setUpdateTime(d.getUpdateTime());
                    ChunkHitVO c = bestByDoc.get(d.getId());
                    v.setScore(c.getScore());
                    v.setSnippet(highlight(c.getChunkText(), req.getKeyword()));
                    return v;
                })
                .collect(Collectors.toList());

        return PageResult.of(hits, req.getPage(), req.getSize());
    }

    //
    private double[] minMax(List<ChunkHitVO> list) {

        //初始min很大；max很小
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (ChunkHitVO c : list) {
            min = Math.min(min, c.getScore());
            max = Math.max(max, c.getScore());
        }
        return new double[]{min, max};
    }

    private double norm(ChunkHitVO c, double[] range) {
        if (c == null) return 0.0;
        if (range[1] - range[0] < 1e-9) return c.getScore() > 0 ? 1.0 : 0.0;
        return (c.getScore() - range[0]) / (range[1] - range[0]);
    }

    private String highlight(String text, String keyword) {
        if (text == null) return "";
        int idx = text.toLowerCase().indexOf(keyword.toLowerCase());
        int window = 80;
        String snippet;
        if (idx < 0) {
            snippet = text.length() > window * 2 ? text.substring(0, window * 2) + "..." : text;
        } else {
            int start = Math.max(0, idx - window);
            int end = Math.min(text.length(), idx + keyword.length() + window);
            snippet = (start > 0 ? "..." : "") + text.substring(start, end) + (end < text.length() ? "..." : "");
        }
        return snippet.replaceAll("(?i)" + java.util.regex.Pattern.quote(keyword), "<mark>$0</mark>");
    }

    public int ragTopN() {
        return RAG_TOP_N;
    }
}

/**
 * 方法依赖关系：
 * 1. search() -> retrieveChunks()
 * 2. retrieveChunks() -> getAccessibleDocIds()
 * 3. getAccessibleDocIds() -> getSpaceIds()
 * 4. getSpaceIds() -> getDocumentIds()
 * 5. getDocumentIds() -> getDocument()
 * 6. getDocument() -> getDocumentMapper()
 * 7. getDocumentMapper() -> getDocumentMapper()
 * 8. getDocumentMapper() -> getDocumentMapper()
 */
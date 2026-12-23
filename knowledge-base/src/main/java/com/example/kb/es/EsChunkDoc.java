package com.example.kb.es;

import java.util.List;

public record EsChunkDoc(
        String chunkId,
        String docId,
        String spaceId,
        String title,
        Integer chunkIndex,
        String chunkText,
        List<String> tags,
        String creatorId,
        String updateTime,
        float[] embedding
) {
}

package com.example.kb.dto;

import lombok.Data;

@Data
public class ChunkHitVO {
    private String chunkId;
    private Long docId;
    private String docTitle;
    private Long spaceId;
    private Integer chunkIndex;
    private String chunkText;
    private Double score;
}

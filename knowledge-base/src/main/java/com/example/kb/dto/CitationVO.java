package com.example.kb.dto;

import lombok.Data;

@Data
public class CitationVO {
    private Long docId;
    private String docTitle;
    private Integer chunkIndex;
    private String quote;
}

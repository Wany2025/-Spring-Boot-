package com.example.kb.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class RagMessageVO {
    private Long id;
    private Long conversationId;
    private String role;
    private String content;
    private List<CitationVO> citations;
    private BigDecimal confidence;
    private LocalDateTime createTime;
}

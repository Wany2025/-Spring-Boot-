package com.example.kb.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class RagAskVO {
    private Long conversationId;
    private String answer;
    private List<CitationVO> citations;
    private BigDecimal confidence;
}

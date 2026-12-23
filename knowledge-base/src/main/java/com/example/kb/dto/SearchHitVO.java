package com.example.kb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SearchHitVO {
    private Long docId;
    private String title;
    private Long spaceId;
    private String snippet;
    private Double score;
    private LocalDateTime updateTime;
}

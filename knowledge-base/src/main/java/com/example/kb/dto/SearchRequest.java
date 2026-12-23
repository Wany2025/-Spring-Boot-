package com.example.kb.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SearchRequest {
    @NotBlank(message = "关键词不能为空")
    private String keyword;
    private Long spaceId;
    private Integer page = 1;
    private Integer size = 10;
}

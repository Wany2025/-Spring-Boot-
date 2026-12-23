package com.example.kb.dto;

import lombok.Data;

import java.util.List;

@Data
public class DocUpdateRequest {
    private String title;
    private String content;
    private List<String> tags;
}

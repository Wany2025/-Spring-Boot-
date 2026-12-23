package com.example.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class DocCreateRequest {
    @NotNull(message = "空间ID不能为空")
    private Long spaceId;
    @NotNull(message = "目录ID不能为空")
    private Long directoryId;
    @NotBlank(message = "标题不能为空")
    private String title;
    private String content;
    private List<String> tags;
}

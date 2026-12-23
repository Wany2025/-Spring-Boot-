package com.example.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DirectoryCreateRequest {
    @NotNull(message = "空间ID不能为空")
    private Long spaceId;
    private Long parentId = 0L;
    @NotBlank(message = "目录名称不能为空")
    private String name;
    private Integer sortOrder = 0;
}

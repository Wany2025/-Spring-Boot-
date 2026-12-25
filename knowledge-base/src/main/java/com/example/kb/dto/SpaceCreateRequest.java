package com.example.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SpaceCreateRequest {
    @NotBlank(message = "空间名称不能为空")
    private String name;
    private String description;
    @NotNull(message = "可见性不能为空")
    private Integer visibility;
    // 仅当 visibility=2 (DEPT) 时必填
    private Long deptId;
}

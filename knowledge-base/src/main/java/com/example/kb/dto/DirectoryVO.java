package com.example.kb.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DirectoryVO {
    private Long id;
    private Long spaceId;
    private Long parentId;
    private String name;
    private Integer sortOrder;
    private LocalDateTime createTime;
    private List<DirectoryVO> children;
}

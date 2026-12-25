package com.example.kb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SpaceVO {
    private Long id;
    private String name;
    private String description;
    private Integer visibility;
    private Long deptId;
    private String deptName;
    private Long ownerId;
    private String ownerName;
    private Long memberCount;
    private Long docCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

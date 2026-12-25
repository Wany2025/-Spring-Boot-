package com.example.kb.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DocVO {
    private Long id;
    private Long spaceId;
    private String spaceName;
    private Long directoryId;
    private String directoryName;
    private String title;
    private String fileName;
    private String fileType;
    private String contentType;
    private Integer chunkCount;
    private Integer esIndexed;
    private Integer browseCount;
    private Integer favoriteCount;
    private Long creatorId;
    private String creatorName;
    private List<String> tags;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

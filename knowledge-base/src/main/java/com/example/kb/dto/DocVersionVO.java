package com.example.kb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocVersionVO {
    private Long id;
    private Long docId;
    private Integer versionNo;
    private String titleSnapshot;
    private String contentSnapshot;
    private Long editorId;
    private String editorName;
    private LocalDateTime createTime;
}

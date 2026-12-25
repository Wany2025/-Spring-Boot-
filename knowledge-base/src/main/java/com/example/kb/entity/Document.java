package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_document")
public class Document {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long spaceId;
    private Long directoryId;
    private String title;
    private String fileName;
    private String fileType;
    private String storageKey;
    private String contentType;
    private String content;
    private Integer chunkCount;
    private Integer esIndexed;
    private Integer browseCount;
    private Integer downloadCount;
    private Long creatorId;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

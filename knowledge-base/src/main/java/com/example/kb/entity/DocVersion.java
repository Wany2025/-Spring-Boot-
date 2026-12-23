package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_doc_version")
public class DocVersion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long docId;
    private Integer versionNo;
    private String titleSnapshot;
    private String contentSnapshot;
    private Long editorId;
    private LocalDateTime createTime;
}

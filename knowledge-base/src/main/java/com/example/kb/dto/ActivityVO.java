package com.example.kb.dto;

import lombok.Data;

@Data
public class ActivityVO {
    private String type;     // CREATE / EDIT / BROWSE / FAVORITE / ASK
    private String text;     // 动态描述
    private String time;     // 相对时间或时间
    private Long docId;      // 关联文档（可空）
    private String docTitle; // 关联文档标题（可空）
}

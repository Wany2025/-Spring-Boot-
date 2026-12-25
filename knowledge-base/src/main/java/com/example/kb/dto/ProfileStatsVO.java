package com.example.kb.dto;

import lombok.Data;

@Data
public class ProfileStatsVO {
    private long docCount;       // 我创建的文档数
    private long favoriteCount;  // 我的收藏数
    private long footprintCount; // 我的足迹数（浏览过的文档数）
    private long contributionCount; // 我的贡献（创建+编辑过的文档版本相关）
}

package com.example.kb.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 后台管理首页 Dashboard 聚合数据
 */
@Data
public class AdminDashboardVO {

    /** 顶部统计卡片 */
    private long userCount;
    private long spaceCount;
    private long docCount;
    private long totalBrowseCount;
    /** 近 7 天新增文档数 */
    private long newDocs7d;
    /** 索引失败的文档数（es_indexed=2） */
    private long failedIndexDocs;

    /** 近 7 天趋势：每天新增文档数 */
    private List<Map<String, Object>> docTrend7d;

    /** 热门关键词词云（从 ES 搜索日志/或基于文档标题聚合） */
    private List<Map<String, Object>> hotWords;
}

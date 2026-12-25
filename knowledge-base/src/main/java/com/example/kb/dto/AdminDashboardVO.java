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
    private long totalDownloadCount;
    /** RAG AI 问答次数（role=user 的消息数） */
    private long aiSearchCount;
    /** 近 7 天新增文档数 */
    private long newDocs7d;
    /** 索引失败的文档数（es_indexed=2） */
    private long failedIndexDocs;

    /** 存储容量（GB） */
    private double storageUsedGB;
    /** MinIO bucket 总大小（字节） */
    private long storageUsedBytes;

    /** 近 7 天趋势：每天新增文档数 */
    private List<Map<String, Object>> docTrend7d;
    /** 近 7 天 AI 问答次数（按天） */
    private List<Map<String, Object>> aiSearchTrend7d;
    /** 近 7 天浏览量（按天） */
    private List<Map<String, Object>> browseTrend7d;
    /** 近 7 天下载量（按天） */
    private List<Map<String, Object>> downloadTrend7d;

    /** 热门关键词词云 */
    private List<Map<String, Object>> hotWords;

    /** 部门人数占比 */
    private List<Map<String, Object>> deptDistribution;

    /** 文档贡献排行 TOP 5 */
    private List<Map<String, Object>> contribRanking;

    /** ES 健康状态 */
    private boolean esOk;
    /** MinIO 健康状态 */
    private boolean minioOk;
}

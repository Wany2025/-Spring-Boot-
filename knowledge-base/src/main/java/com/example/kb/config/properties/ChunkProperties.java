package com.example.kb.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 分块配置属性类
 * 用于配置分块处理的相关参数，包括分块大小、重叠部分和最小分块大小
 */
@Data
@ConfigurationProperties(prefix = "chunk")
public class ChunkProperties {
    private int size = 500;
    private int overlap = 100;
    private int minSize = 50;
}

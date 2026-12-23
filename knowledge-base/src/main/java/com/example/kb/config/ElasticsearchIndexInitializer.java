package com.example.kb.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.StringReader;

@Slf4j
@Component
@RequiredArgsConstructor
public class ElasticsearchIndexInitializer {

    public static final String INDEX = "kb_document_chunks";

    private final ElasticsearchClient elasticsearchClient;

    @PostConstruct
    public void init() {
        try {
            boolean exists = elasticsearchClient.indices()
                    .exists(e -> e.index(INDEX)).value();
            if (exists) {
                log.info("ES 索引 {} 已存在，跳过创建", INDEX);
                return;
            }
            byte[] bytes = new ClassPathResource("es-mapping.json").getInputStream().readAllBytes();
            String mapping = new String(bytes);
            elasticsearchClient.indices().create(c -> c.index(INDEX).withJson(new StringReader(mapping)));
            log.info("ES 索引 {} 创建成功", INDEX);
        } catch (Exception e) {
            log.warn("ES 索引初始化失败（ES 服务可能未启动，可稍后启动后调用重建接口）: {}", e.getMessage());
        }
    }
}

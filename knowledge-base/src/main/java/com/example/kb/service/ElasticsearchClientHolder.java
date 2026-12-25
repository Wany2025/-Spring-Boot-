package com.example.kb.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * ES 健康检查封装
 */
@Component
@RequiredArgsConstructor
public class ElasticsearchClientHolder {

    private final ElasticsearchClient client;

    public boolean ping() throws IOException {
        return client.ping().value();
    }
}

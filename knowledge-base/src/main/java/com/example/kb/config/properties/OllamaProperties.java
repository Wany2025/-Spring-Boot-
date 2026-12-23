package com.example.kb.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "ollama")
public class OllamaProperties {
    private String baseUrl = "http://localhost:11434";
    private String embeddingModel = "bge-large";
    private String llmModel = "qwen3.5:0.8b";
    private int embeddingDims = 1024;
}

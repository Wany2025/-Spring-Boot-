package com.example.kb.ai;

import com.example.kb.config.properties.OllamaProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OllamaEmbeddingService implements EmbeddingService {

    private final OllamaProperties props;
    private final RestTemplate restTemplate;

    public OllamaEmbeddingService(OllamaProperties props, RestTemplateBuilder builder) {
        this.props = props;
        this.restTemplate = builder.build();
    }

    @Override
    public float[] embed(String text) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getEmbeddingModel());
        body.put("prompt", text);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(new MediaType("application", "json", StandardCharsets.UTF_8));
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> resp = restTemplate.postForEntity(
                    props.getBaseUrl() + "/api/embeddings", request, Map.class);

            Object emb = resp.getBody() != null ? resp.getBody().get("embedding") : null;
            if (!(emb instanceof List<?> list) || list.isEmpty()) {
                throw new IllegalStateException("Ollama 返回空向量");
            }
            float[] arr = new float[list.size()];
            for (int i = 0; i < list.size(); i++) {
                arr[i] = ((Number) list.get(i)).floatValue();
            }
            return arr;
        } catch (Exception e) {
            log.error("Ollama embedding 调用失败: {}", e.getMessage(), e);
            throw new IllegalStateException("向量化失败: " + e.getMessage(), e);
        }
    }
}

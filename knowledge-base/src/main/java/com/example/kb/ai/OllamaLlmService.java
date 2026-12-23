package com.example.kb.ai;

import com.example.kb.config.properties.OllamaProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@Primary
public class OllamaLlmService implements LlmService {

    private final OllamaProperties props;
    private final RestTemplate restTemplate;

    public OllamaLlmService(OllamaProperties props, RestTemplateBuilder builder) {
        this.props = props;
        // LLM 生成慢，readTimeout 必须足够长（小模型处理长 context 需要几十秒）
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(180))
                .build();
    }

    @Override
    public String generate(String systemPrompt, String userPrompt, boolean json) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getLlmModel());
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            body.put("system", systemPrompt);
        }
        body.put("prompt", userPrompt);
        body.put("stream", false);
        if (json) body.put("format", "json");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(new MediaType("application", "json", StandardCharsets.UTF_8));
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            String url = props.getBaseUrl() + "/api/generate";
            ResponseEntity<Map> resp = restTemplate.postForEntity(url, request, Map.class);

            Object content = resp.getBody() != null ? resp.getBody().get("response") : null;
            if (content == null) {
                throw new IllegalStateException("Ollama response 为空");
            }
            String raw = content.toString();
            // 清 BOM
            if (raw.startsWith("\uFEFF")) raw = raw.substring(1);
            raw = raw.trim();
            log.info("Ollama resp len={}, first80={}", raw.length(), raw.length() > 80 ? raw.substring(0, 80) : raw);
            return raw;
        } catch (Exception e) {
            log.error("Ollama LLM 调用失败: {}", e.getMessage(), e);
            throw new IllegalStateException("大模型调用失败: " + e.getMessage(), e);
        }
    }
}

package com.example.kb.ai;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
public class RagPromptBuilder {

    private String template;

    @PostConstruct
    public void init() throws IOException {
        template = new String(new ClassPathResource("prompts/rag-system-prompt.txt")
                .getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    public String build(String context, String history, String question) {
        return template
                .replace("${context}", context == null ? "" : context)
                .replace("${history}", history == null ? "" : history)
                .replace("${question}", question == null ? "" : question);
    }
}

package com.example.kb.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RagAskRequest {
    private Long conversationId;
    @NotBlank(message = "问题不能为空")
    private String question;
}

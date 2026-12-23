package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.dto.ConversationVO;
import com.example.kb.dto.RagAskRequest;
import com.example.kb.dto.RagAskVO;
import com.example.kb.dto.RagMessageVO;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.ConversationService;
import com.example.kb.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;
    private final ConversationService conversationService;

    @PostMapping("/ask")
    public Result<RagAskVO> ask(@Valid @RequestBody RagAskRequest req) {
        return Result.ok(ragService.ask(req));
    }

    @GetMapping("/conversations")
    public Result<List<ConversationVO>> conversations() {
        return Result.ok(conversationService.list(SecurityUtils.currentUserId()));
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<List<RagMessageVO>> messages(@PathVariable Long id) {
        return Result.ok(conversationService.messages(id, SecurityUtils.currentUserId()));
    }

    @DeleteMapping("/conversations/{id}")
    public Result<Void> deleteConversation(@PathVariable Long id) {
        conversationService.delete(id, SecurityUtils.currentUserId());
        return Result.ok();
    }
}

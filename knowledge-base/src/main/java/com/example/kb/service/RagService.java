package com.example.kb.service;

import com.example.kb.ai.LlmService;
import com.example.kb.ai.RagPromptBuilder;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.*;
import com.example.kb.entity.RagConversation;
import com.example.kb.entity.RagMessage;
import com.example.kb.mapper.RagMessageMapper;
import com.example.kb.security.SecurityUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private static final double INSUFFICIENT_THRESHOLD = 0.3;
    private static final int HISTORY_LIMIT = 12;

    private final ConversationService conversationService;
    private final SearchService searchService;
    private final PermissionService permissionService;
    private final LlmService llmService;
    private final RagPromptBuilder ragPromptBuilder;
    private final RagMessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    public RagAskVO ask(RagAskRequest req) {
        Long userId = SecurityUtils.currentUserId();
        String role = SecurityUtils.currentRole();

        Long conversationId = req.getConversationId();
        if (conversationId == null) {
            String title = req.getQuestion().length() > 30 ? req.getQuestion().substring(0, 30) : req.getQuestion();
            RagConversation conv = conversationService.create(userId, title);
            conversationId = conv.getId();
        } else {
            conversationService.checkOwner(conversationId, userId);
        }

        String history = buildHistory(conversationId);

        saveMessage(conversationId, "user", req.getQuestion(), null, null);


        //问答入口，先检索可访问的文档
        Set<Long> accessible = permissionService.getAccessibleDocIds(userId, role);
        List<ChunkHitVO> chunks = searchService.retrieveChunks(
                req.getQuestion(), accessible, searchService.ragTopN());
        log.info("RAG question='{}', accessibleDocs={}, retrievedChunks={}",
                req.getQuestion(), accessible.size(), chunks.size());
        if (!chunks.isEmpty()) {
            chunks.stream().limit(3).forEach(c ->
                    log.info("  chunk: docId={} score={} text前100={}", c.getDocId(), c.getScore(),
                            c.getChunkText() != null && c.getChunkText().length() > 100
                                    ? c.getChunkText().substring(0, 100) : c.getChunkText()));
        }

        String answer;
        List<CitationVO> citations;
        BigDecimal confidence;

        if (chunks.isEmpty()) {
            answer = "知识不足，当前权限范围内未检索到相关资料。";
            citations = List.of();
            confidence = BigDecimal.ZERO;
        } else {
            String context = buildContext(chunks);
            String prompt = ragPromptBuilder.build(context, history, req.getQuestion());
            try {
                String raw = llmService.generate("你是企业知识库智能助手。", prompt, true);
                LlmParsed parsed = parseAnswer(raw);
                citations = validateCitations(parsed.citations, chunks);
                confidence = parsed.confidence;
                // 核心判断：直接信任 LLM 的 answer 文本而非 confidence 数值
                // 小模型给的 confidence 经常偏低或不准
                if (parsed.answer == null || parsed.answer.isBlank() || parsed.answer.contains("知识不足")) {
                    answer = "知识不足，未能从知识库中找到足够依据回答该问题。";
                    citations = List.of();
                    // 如果 LLM 明确说了知识不足，给个低 confidence
                    if (parsed.answer != null && parsed.answer.contains("知识不足")) {
                        confidence = BigDecimal.valueOf(0.1);
                    }
                } else {
                    answer = cleanAnswerText(parsed.answer);
                    // 如果 LLM 给的 confidence 太低（但 answer 有效），兜底
                    if (parsed.confidence.doubleValue() < 0.3) {
                        confidence = BigDecimal.valueOf(0.6);
                    }
                    // 关键兜底：小模型经常把引用信息写进 answer 文本而不填 citations 数组，
                    // 导致前端引用卡片不显示。这里只要 citations 为空，就用检索到的 top chunks 自动补全
                    if (citations == null || citations.isEmpty()) {
                        citations = autoFillCitations(chunks);
                    }
                }
            } catch (Exception e) {
                log.error("RAG 生成失败", e);
                answer = "知识不足，智能问答服务暂时不可用，请稍后重试。";
                citations = List.of();
                confidence = BigDecimal.ZERO;
            }
        }

        saveMessage(conversationId, "assistant", answer, citations, confidence);
        conversationService.touch(conversationId);

        RagAskVO vo = new RagAskVO();
        vo.setConversationId(conversationId);
        vo.setAnswer(answer);
        vo.setCitations(citations);
        vo.setConfidence(confidence);
        return vo;
    }

    /**
     * 小模型常把引用信息（citations / 来源 / doc_id 等）当作文字塞进 answer，
     * 把这部分噪音剥掉，只保留真正的回答正文。
     */
    private String cleanAnswerText(String answer) {
        if (answer == null) return "";
        String s = answer.trim();
        // 剥离 "citations:" 及其后的内容（模型常把引用 JSON 写在 answer 末尾）
        int idx = s.toLowerCase().indexOf("citations");
        if (idx > 0) {
            // 只在 citations 后面跟冒号/换行 时才认为是误塞的，避免误伤正文里正常提到"引用"的地方
            String tail = s.substring(idx).replaceAll("\\s+", " ");
            if (tail.startsWith("citations:") || tail.startsWith("citations：") || tail.startsWith("citations [")) {
                s = s.substring(0, idx).trim();
            }
        }
        return s;
    }

    /**
     * 当 LLM 没有输出有效 citations 数组时，用检索到的 top chunks 自动补全引用列表。
     * 引用素材来自真实检索结果，不会瞎编；取前 5 条足够展示。
     */
    private List<CitationVO> autoFillCitations(List<ChunkHitVO> chunks) {
        List<CitationVO> list = new ArrayList<>();
        for (ChunkHitVO c : chunks) {
            if (list.size() >= 5) break;
            CitationVO vo = new CitationVO();
            vo.setDocId(c.getDocId());
            vo.setDocTitle(c.getDocTitle());
            vo.setChunkIndex(c.getChunkIndex());
            // quote 取 chunkText 前 80 字，避免引用卡片过长
            String t = c.getChunkText();
            vo.setQuote(t != null && t.length() > 80 ? t.substring(0, 80) + "..." : t);
            list.add(vo);
        }
        return list;
    }

    private String buildContext(List<ChunkHitVO> chunks) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            ChunkHitVO c = chunks.get(i);
            sb.append("[片段").append(i + 1).append("] 来自《").append(c.getDocTitle())
                    .append("》(文档ID:").append(c.getDocId())
                    .append(", 片段序号:").append(c.getChunkIndex()).append(")\n")
                    .append(c.getChunkText()).append("\n\n");
        }
        return sb.toString();
    }

    private String buildHistory(Long conversationId) {
        Long userId = SecurityUtils.currentUserId();
        List<RagMessageVO> msgs = conversationService.messages(conversationId, userId);
        int from = Math.max(0, msgs.size() - HISTORY_LIMIT);
        StringBuilder sb = new StringBuilder();
        for (RagMessageVO m : msgs.subList(from, msgs.size())) {
            sb.append("user".equals(m.getRole()) ? "用户: " : "助手: ")
                    .append(m.getContent()).append("\n");
        }
        return sb.toString();
    }

    private void saveMessage(Long conversationId, String role, String content,
                             List<CitationVO> citations, BigDecimal confidence) {
        RagMessage m = new RagMessage();
        m.setConversationId(conversationId);
        m.setRole(role);
        m.setContent(content);
        m.setConfidence(confidence);
        if (citations != null && !citations.isEmpty()) {
            try {
                m.setCitations(objectMapper.writeValueAsString(citations));
            } catch (Exception e) {
                log.warn("引用序列化失败", e);
            }
        }
        messageMapper.insert(m);
    }

    private LlmParsed parseAnswer(String raw) throws Exception {
        String json = stripCodeFence(raw);
        JsonNode root = objectMapper.readTree(json);
        LlmParsed p = new LlmParsed();
        p.answer = root.path("answer").asText("").trim();

        // confidence 兜底：小模型常漏 confidence 字段，根据 answer 和 citations 推断
        double conf = root.path("confidence").asDouble(-1);
        if (conf < 0) {
            // LLM 没返回 confidence → 智能推断
            boolean hasMeaningfulAnswer = !p.answer.isEmpty() && !p.answer.contains("知识不足");
            boolean hasCitations = root.path("citations").isArray() && root.path("citations").size() > 0;
            if (hasMeaningfulAnswer && hasCitations) {
                conf = 0.75;  // 有回答有引用 → 高置信
            } else if (hasMeaningfulAnswer) {
                conf = 0.55;  // 有回答但无引用 → 中等
            } else if (p.answer.contains("知识不足")) {
                conf = 0.1;   // LLM 明确说不足
            } else {
                conf = 0.0;   // 真正空
            }
            log.info("LLM 未返回 confidence，智能推断为 {}（answer={}, citations有={}）", conf,
                    p.answer.isEmpty() ? "空" : p.answer.substring(0, Math.min(30, p.answer.length())), hasCitations);
        }
        p.confidence = BigDecimal.valueOf(conf);

        List<CitationVO> list = new ArrayList<>();
        JsonNode cit = root.path("citations");
        if (cit.isArray()) {
            for (JsonNode c : cit) {
                CitationVO vo = new CitationVO();
                vo.setDocId(parseLong(c.path("doc_id").asText()));
                vo.setDocTitle(c.path("doc_title").asText());
                vo.setChunkIndex(c.path("chunk_index").asInt());
                vo.setQuote(c.path("quote").asText());
                list.add(vo);
            }
        }
        p.citations = list;
        return p;
    }

    private List<CitationVO> validateCitations(List<CitationVO> citations, List<ChunkHitVO> chunks) {
        if (citations == null) return List.of();
        Set<Long> docIds = chunks.stream().map(ChunkHitVO::getDocId).collect(Collectors.toSet());
        Set<String> keys = chunks.stream()
                .map(c -> c.getDocId() + ":" + c.getChunkIndex()).collect(Collectors.toSet());
        return citations.stream()
                .filter(c -> c.getDocId() != null && docIds.contains(c.getDocId()))
                .filter(c -> c.getChunkIndex() == null
                        || keys.contains(c.getDocId() + ":" + c.getChunkIndex()))
                .collect(Collectors.toList());
    }

    private String stripCodeFence(String raw) {
        String s = raw == null ? "" : raw.trim();
        // 处理可能的 code fence
        if (s.startsWith("```")) {
            int first = s.indexOf('\n');
            if (first > 0) s = s.substring(first + 1);
            if (s.endsWith("```")) s = s.substring(0, s.length() - 3);
            s = s.trim();
        }
        // 提取第一个 { 到最后一个 } 之间的 JSON
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start >= 0 && end > start) {
            s = s.substring(start, end + 1);
        }
        return s.trim();
    }

    private Long parseLong(String s) {
        if (s == null) return null;
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static class LlmParsed {
        String answer;
        List<CitationVO> citations;
        BigDecimal confidence;
    }
}

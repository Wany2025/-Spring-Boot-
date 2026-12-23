package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.CitationVO;
import com.example.kb.dto.ConversationVO;
import com.example.kb.dto.RagMessageVO;
import com.example.kb.entity.RagConversation;
import com.example.kb.entity.RagMessage;
import com.example.kb.mapper.RagConversationMapper;
import com.example.kb.mapper.RagMessageMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
/*

已检查

 */
public class ConversationService {

    private final RagConversationMapper conversationMapper;
    private final RagMessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    public List<ConversationVO> list(Long userId) {
        List<RagConversation> list = conversationMapper.selectList(
                new LambdaQueryWrapper<RagConversation>()
                        .eq(RagConversation::getUserId, userId)
                        .orderByDesc(RagConversation::getUpdateTime));
        return list.stream().map(c -> {
            ConversationVO vo = new ConversationVO();
            vo.setId(c.getId());
            vo.setTitle(c.getTitle());
            vo.setCreateTime(c.getCreateTime());
            vo.setUpdateTime(c.getUpdateTime());
            return vo;
        }).toList();
    }

    public RagConversation create(Long userId, String title) {
        RagConversation c = new RagConversation();
        c.setUserId(userId);
        c.setTitle(title == null || title.isBlank() ? "新对话" : title);
        conversationMapper.insert(c);
        return c;
    }

    public void touch(Long conversationId) {
        RagConversation c = conversationMapper.selectById(conversationId);
        if (c != null) {
            c.setUpdateTime(LocalDateTime.now());
            conversationMapper.updateById(c);
        }
    }

    public List<RagMessageVO> messages(Long conversationId, Long userId) {
        checkOwner(conversationId, userId);
        List<RagMessage> list = messageMapper.selectList(
                new LambdaQueryWrapper<RagMessage>()
                        .eq(RagMessage::getConversationId, conversationId)
                        .orderByAsc(RagMessage::getCreateTime));
        return list.stream().map(m -> {
            RagMessageVO vo = new RagMessageVO();
            vo.setId(m.getId());
            vo.setConversationId(m.getConversationId());
            vo.setRole(m.getRole());
            vo.setContent(m.getContent());
            vo.setConfidence(m.getConfidence());
            vo.setCreateTime(m.getCreateTime());
            vo.setCitations(parseCitations(m.getCitations()));
            return vo;
        }).toList();
    }

    //只有会话所有者才能删除会话
    public void delete(Long conversationId, Long userId) {
        checkOwner(conversationId, userId);
        //先删除消息
        messageMapper.delete(new LambdaQueryWrapper<RagMessage>()
                .eq(RagMessage::getConversationId, conversationId));
        //再删除会话
        conversationMapper.deleteById(conversationId);
    }

    public void checkOwner(Long conversationId, Long userId) {
        RagConversation c = conversationMapper.selectById(conversationId);
        if (c == null) throw new BusinessException(404, "会话不存在");
        if (!c.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该会话");
        }
    }

    private List<CitationVO> parseCitations(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<CitationVO>>() {
            });
        } catch (Exception e) {
            log.warn("引用解析失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}

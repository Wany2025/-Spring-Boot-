package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.entity.DocTag;
import com.example.kb.entity.Tag;
import com.example.kb.mapper.DocTagMapper;
import com.example.kb.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagMapper tagMapper;
    private final DocTagMapper docTagMapper;

    public List<String> getTagNamesByDocId(Long docId) {
        List<DocTag> docTags = docTagMapper.selectList(
                new LambdaQueryWrapper<DocTag>().eq(DocTag::getDocId, docId));
        if (docTags.isEmpty()) return List.of();
        List<Long> tagIds = docTags.stream().map(DocTag::getTagId).toList();
        return tagMapper.selectBatchIds(tagIds).stream()
                .map(Tag::getName).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveDocTags(Long docId, List<String> names) {
        docTagMapper.delete(new LambdaQueryWrapper<DocTag>().eq(DocTag::getDocId, docId));
        if (names == null || names.isEmpty()) return;
        for (String name : names.stream().distinct().filter(s -> !s.isBlank()).toList()) {
            Tag tag = tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, name));
            if (tag == null) {
                tag = new Tag();
                tag.setName(name);
                tagMapper.insert(tag);
            }
            DocTag dt = new DocTag();
            dt.setDocId(docId);
            dt.setTagId(tag.getId());
            docTagMapper.insert(dt);
        }
    }

    public List<String> allTags() {
        return tagMapper.selectList(null).stream().map(Tag::getName).collect(Collectors.toList());
    }

    public List<Tag> searchTags(String keyword) {
        LambdaQueryWrapper<Tag> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.like(Tag::getName, keyword);
        }
        w.last("limit 30");
        return new ArrayList<>(tagMapper.selectList(w));
    }
}

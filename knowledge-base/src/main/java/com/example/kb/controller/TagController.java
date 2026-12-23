package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.entity.Tag;
import com.example.kb.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @GetMapping
    public Result<List<String>> all() {
        return Result.ok(tagService.allTags());
    }

    @GetMapping("/search")
    public Result<List<String>> search(@RequestParam(required = false) String keyword) {
        return Result.ok(tagService.searchTags(keyword).stream()
                .map(Tag::getName).collect(Collectors.toList()));
    }
}

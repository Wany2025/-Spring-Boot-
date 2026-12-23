package com.example.kb.controller;

import com.example.kb.common.PageResult;
import com.example.kb.common.Result;
import com.example.kb.dto.SearchHitVO;
import com.example.kb.dto.SearchRequest;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.SearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @PostMapping
    public Result<PageResult<SearchHitVO>> search(@Valid @RequestBody SearchRequest req) {
        return Result.ok(searchService.search(req,
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }
}

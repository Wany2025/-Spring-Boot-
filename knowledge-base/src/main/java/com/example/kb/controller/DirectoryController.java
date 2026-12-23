package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.dto.DirectoryCreateRequest;
import com.example.kb.dto.DirectoryVO;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.DirectoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/directories")
@RequiredArgsConstructor
public class DirectoryController {

    private final DirectoryService directoryService;

    @GetMapping
    public Result<List<DirectoryVO>> tree(@RequestParam Long spaceId) {
        return Result.ok(directoryService.tree(spaceId, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PostMapping
    public Result<DirectoryVO> create(@Valid @RequestBody DirectoryCreateRequest req) {
        return Result.ok(directoryService.create(req, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PutMapping("/{id}/rename")
    public Result<DirectoryVO> rename(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.ok(directoryService.rename(id, body.get("name"),
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        directoryService.delete(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }
}

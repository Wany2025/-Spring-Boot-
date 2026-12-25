package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.dto.AddMemberRequest;
import com.example.kb.dto.SpaceCreateRequest;
import com.example.kb.dto.SpaceVO;
import com.example.kb.dto.UserVO;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.SpaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/spaces")
@RequiredArgsConstructor
public class SpaceController {

    private final SpaceService spaceService;

    @GetMapping
    public Result<List<SpaceVO>> list() {
        Long uid = SecurityUtils.currentUserId();
        String role = SecurityUtils.currentRole();
        return Result.ok(spaceService.list(uid, role));
    }

    @GetMapping("/{id}")
    public Result<SpaceVO> detail(@PathVariable Long id) {
        return Result.ok(spaceService.detail(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PostMapping
    public Result<SpaceVO> create(@Valid @RequestBody SpaceCreateRequest req) {
        return Result.ok(spaceService.create(req, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PutMapping("/{id}")
    public Result<SpaceVO> update(@PathVariable Long id, @RequestBody SpaceCreateRequest req) {
        return Result.ok(spaceService.update(id, req, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        spaceService.delete(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }

    @GetMapping("/{id}/members")
    public Result<List<UserVO>> members(@PathVariable Long id) {
        return Result.ok(spaceService.members(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PostMapping("/{id}/members")
    public Result<Void> addMember(@PathVariable Long id, @Valid @RequestBody AddMemberRequest req) {
        spaceService.addMember(id, req.getUserId(), SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }

    @DeleteMapping("/{id}/members/{userId}")
    public Result<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
        spaceService.removeMember(id, userId, SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }
}

package com.example.kb.controller;

import com.example.kb.common.PageResult;
import com.example.kb.common.Result;
import com.example.kb.dto.AdminDashboardVO;
import com.example.kb.dto.AdminUserVO;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // ============ Dashboard ============

    @GetMapping("/dashboard")
    public Result<AdminDashboardVO> dashboard() {
        return Result.ok(adminService.dashboard());
    }

    // ============ 用户管理 ============

    @GetMapping("/users")
    public Result<PageResult<AdminUserVO>> users(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.listUsers(page, size, keyword));
    }

    @PostMapping("/users/{id}/status")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        adminService.toggleStatus(id, body.get("status"), SecurityUtils.currentUserId());
        return Result.ok();
    }

    @PostMapping("/users/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        adminService.resetPassword(id, body.get("newPassword"));
        return Result.ok();
    }

    @PostMapping("/users/{id}/role")
    public Result<Void> updateRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        adminService.updateRole(id, body.get("role"), SecurityUtils.currentUserId());
        return Result.ok();
    }
}

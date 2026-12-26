package com.example.kb.controller;

import com.example.kb.common.PageResult;
import com.example.kb.common.Result;
import com.example.kb.dto.AdminDashboardVO;
import com.example.kb.dto.AdminUserVO;
import com.example.kb.entity.Department;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.AdminService;
import com.example.kb.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final DepartmentService departmentService;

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

    @PostMapping("/users/{id}/dept")
    public Result<Void> updateUserDept(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        departmentService.assignUserDept(id, body.get("deptId"));
        return Result.ok();
    }

    // ============ 部门管理 ============

    @GetMapping("/departments")
    public Result<List<Department>> listDepartments() {
        return Result.ok(departmentService.listAll());
    }

    @PostMapping("/departments")
    public Result<Department> createDepartment(@RequestBody Map<String, String> body) {
        return Result.ok(departmentService.create(body.get("name"), body.get("code")));
    }

    @PutMapping("/departments/{id}")
    public Result<Void> updateDepartment(@PathVariable Long id, @RequestBody Map<String, String> body) {
        departmentService.update(id, body.get("name"), body.get("code"));
        return Result.ok();
    }

    @DeleteMapping("/departments/{id}")
    public Result<Void> deleteDepartment(@PathVariable Long id) {
        departmentService.delete(id);
        return Result.ok();
    }

    // ============ 登录日志 ============

    @GetMapping("/login-logs")
    public Result<PageResult<Map<String, Object>>> loginLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer status) {
        return Result.ok(adminService.listLoginLogs(page, size, username, status));
    }

    // ============ 空间管理 ============

    @GetMapping("/spaces")
    public Result<PageResult<Map<String, Object>>> listSpaces(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.listAllSpaces(page, size, keyword));
    }

    @DeleteMapping("/spaces/{id}")
    public Result<Void> deleteSpace(@PathVariable Long id) {
        adminService.deleteSpaceCascade(id);
        return Result.ok();
    }

    // ============ 文章管理 ============

    @GetMapping("/documents")
    public Result<PageResult<Map<String, Object>>> listDocuments(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long spaceId,
            @RequestParam(required = false) Long creatorId) {
        return Result.ok(adminService.listAllDocuments(page, size, keyword, spaceId, creatorId));
    }

    @DeleteMapping("/documents/{id}")
    public Result<Void> deleteDocument(@PathVariable Long id) {
        adminService.deleteDocumentCascade(id);
        return Result.ok();
    }
}


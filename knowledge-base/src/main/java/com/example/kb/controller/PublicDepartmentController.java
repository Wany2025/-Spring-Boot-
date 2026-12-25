package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.entity.Department;
import com.example.kb.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 普通登录用户都可以拉取部门列表（创建"部门内"空间时选部门用）
 * 写操作（增删改）走 /api/admin/departments，仅管理员可用
 */
@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class PublicDepartmentController {

    private final DepartmentService departmentService;

    @GetMapping
    public Result<List<Department>> list() {
        return Result.ok(departmentService.listAll());
    }
}

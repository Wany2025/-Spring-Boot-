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

/**
 * 目录控制器类，处理目录相关的HTTP请求
 * 提供目录树查询、创建、重命名和删除等功能
 */
@RestController
@RequestMapping("/api/directories")
@RequiredArgsConstructor
public class DirectoryController {

    /**
     * 目录服务接口，用于处理目录相关的业务逻辑
     */
    private final DirectoryService directoryService;

    /**
     * 获取目录树结构接口
     * @param spaceId 空间ID，用于指定要查询的目录所属空间
     * @return 返回目录树结构数据
     */
    @GetMapping
    public Result<List<DirectoryVO>> tree(@RequestParam Long spaceId) {
        return Result.ok(directoryService.tree(spaceId, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

/**
 * 创建目录的接口方法
 * @param req 包含目录创建信息的请求对象，使用@Valid进行参数校验
 * @return 返回操作结果，包含创建的目录信息
 */
    @PostMapping
    public Result<DirectoryVO> create(@Valid @RequestBody DirectoryCreateRequest req) {
    // 调用目录服务创建目录，传入当前用户ID和角色信息
        return Result.ok(directoryService.create(req, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    /**
     * 重命名目录接口
     * @param id 目录ID，标识要重命名的目录
     * @param body 包含新目录名称的请求体
     * @return 返回操作结果，包含重命名后的目录信息
     */
    @PutMapping("/{id}/rename")
    public Result<DirectoryVO> rename(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.ok(directoryService.rename(id, body.get("name"),
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    /**
     * 删除目录接口
     * @param id 目录ID，标识要删除的目录
     * @return 返回操作结果，删除成功返回空结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        directoryService.delete(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }
}

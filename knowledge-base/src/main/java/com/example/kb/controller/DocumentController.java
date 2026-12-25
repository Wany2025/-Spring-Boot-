package com.example.kb.controller;

import com.example.kb.common.PageResult;
import com.example.kb.common.Result;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.*;
import com.example.kb.entity.Document;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.DocumentService;
import com.example.kb.service.PermissionService;
import com.example.kb.service.StorageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentMapper documentMapper;
    private final PermissionService permissionService;
    private final StorageService storageService;
    private final com.example.kb.mapper.DownloadLogMapper downloadLogMapper;

    @GetMapping
    public Result<PageResult<DocVO>> list(
            @RequestParam(required = false) Long spaceId,
            @RequestParam(defaultValue = "0") Long directoryId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.ok(documentService.listByDirectory(spaceId, directoryId, page, size,
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @GetMapping("/recent")
    public Result<List<DocVO>> recent() {
        return Result.ok(documentService.recent(SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @GetMapping("/hot")
    public Result<List<DocVO>> hot(@RequestParam(defaultValue = "6") int limit) {
        return Result.ok(documentService.hot(SecurityUtils.currentUserId(), SecurityUtils.currentRole(), limit));
    }

    @GetMapping("/{id}")
    public Result<DocDetailVO> detail(@PathVariable Long id) {
        return Result.ok(documentService.detail(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PostMapping
    public Result<DocDetailVO> create(@Valid @RequestBody DocCreateRequest req) {
        return Result.ok(documentService.createOnline(req,
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PostMapping("/upload")
    public Result<DocDetailVO> upload(
            @RequestParam Long spaceId,
            @RequestParam Long directoryId,
            @RequestParam(required = false) String title,
            @RequestParam("file") MultipartFile file) {
        return Result.ok(documentService.upload(spaceId, directoryId, title, file,
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @PutMapping("/{id}")
    public Result<DocDetailVO> update(@PathVariable Long id, @RequestBody DocUpdateRequest req) {
        return Result.ok(documentService.update(id, req,
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        documentService.delete(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }

    @PostMapping("/{id}/reindex")
    public Result<Void> reindex(@PathVariable Long id) {
        documentService.reindex(id, SecurityUtils.currentUserId(), SecurityUtils.currentRole());
        return Result.ok();
    }

    @GetMapping("/{id}/versions")
    public Result<List<DocVersionVO>> versions(@PathVariable Long id) {
        return Result.ok(documentService.versions(id,
                SecurityUtils.currentUserId(), SecurityUtils.currentRole()));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        Document d = documentMapper.selectById(id);
        if (d == null) throw new BusinessException(404, "文档不存在");
        Long currentUserId = SecurityUtils.currentUserId();
        permissionService.checkCanReadDoc(currentUserId, SecurityUtils.currentRole(), d);
        // 下载次数 +1
        d.setDownloadCount((d.getDownloadCount() == null ? 0 : d.getDownloadCount()) + 1);
        documentMapper.updateById(d);
        // 写入下载日志
        try {
            com.example.kb.entity.DownloadLog logEntry = new com.example.kb.entity.DownloadLog();
            logEntry.setDocId(id);
            logEntry.setUserId(currentUserId);
            logEntry.setCreateTime(java.time.LocalDateTime.now());
            downloadLogMapper.insert(logEntry);
        } catch (Exception e) {
            // 日志写入失败不影响下载
        }
        try {
            byte[] bytes;
            String filename;
            if ("UPLOADED".equals(d.getContentType())) {
                try (InputStream is = storageService.download(d.getStorageKey())) {
                    bytes = is.readAllBytes();
                }
                filename = d.getFileName();
            } else {
                bytes = (d.getContent() == null ? "" : d.getContent()).getBytes(StandardCharsets.UTF_8);
                filename = d.getTitle() + ".md";
            }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentDispositionFormData("attachment",
                    URLEncoder.encode(filename == null ? "file" : filename, StandardCharsets.UTF_8));
            return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            throw new BusinessException("下载失败: " + e.getMessage());
        }
    }
}

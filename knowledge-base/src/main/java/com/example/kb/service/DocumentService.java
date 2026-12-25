package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.kb.common.PageResult;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.*;
import com.example.kb.entity.*;
import com.example.kb.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentMapper documentMapper;
    private final DocVersionMapper docVersionMapper;
    private final SpaceMapper spaceMapper;
    private final DirectoryMapper directoryMapper;
    private final UserMapper userMapper;
    private final UserFavoriteMapper userFavoriteMapper;
    private final PermissionService permissionService;
    private final DocParsePipeline docParsePipeline;
    private final ElasticsearchService elasticsearchService;
    private final StorageService storageService;
    private final TagService tagService;
    private final ProfileService profileService;
    private final BrowseLogMapper browseLogMapper;
    private final DownloadLogMapper downloadLogMapper;

    /** 允许上传解析的文件扩展名白名单（Tika 可解析的常见办公/文本格式） */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "md", "txt", "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx");

    public DocDetailVO createOnline(DocCreateRequest req, Long userId, String role) {
        Space space = requireSpace(req.getSpaceId());

        // 检查用户是否有权限读取空间，能读才能写文档
        permissionService.checkCanReadSpace(userId, role, space);

        Document d = new Document();
        d.setSpaceId(req.getSpaceId());
        d.setDirectoryId(req.getDirectoryId());
        d.setTitle(req.getTitle());
        d.setContentType("ONLINE_MD");
        d.setContent(req.getContent());
        d.setCreatorId(userId);
        d.setChunkCount(0);
        d.setEsIndexed(0);
        d.setBrowseCount(0);

        // 写入Mysql数据库
        documentMapper.insert(d);

        // 保存文档标签
        tagService.saveDocTags(d.getId(), req.getTags());

        // 触发异步索引解析
        triggerIndexAfterCommit(d.getId());

        // 清空缓存
        permissionService.evictAllDocCaches();

        // 返回文档详情
        return detail(d.getId(), userId, role);
    }

    public DocDetailVO upload(Long spaceId, Long directoryId, String title, MultipartFile file,
                              Long userId, String role) {
        Space space = requireSpace(spaceId);
        permissionService.checkCanReadSpace(userId, role, space);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "文件不能为空");
        }
        try {
            String original = file.getOriginalFilename();
            String ext = ext(original);
            if (!ALLOWED_EXTENSIONS.contains(ext)) {
                throw new BusinessException(400, "不支持的文件类型: " + ext + "，仅支持 md/txt/pdf/doc/docx/ppt/pptx/xls/xlsx");
            }

            //文件存到 MinIO 存储中
            String key = storageService.upload(original, file.getInputStream(), file.getContentType(), file.getSize());
            Document d = new Document();
            d.setSpaceId(spaceId);
            d.setDirectoryId(directoryId);
            d.setTitle(title != null && !title.isBlank() ? title : original);
            d.setFileName(original);
            d.setFileType(ext(original));
            d.setStorageKey(key);
            d.setContentType("UPLOADED");
            d.setCreatorId(userId);
            d.setChunkCount(0);
            d.setEsIndexed(0);
            d.setBrowseCount(0);

            // 写入Mysql数据库
            documentMapper.insert(d);

            // 触发异步索引解析
            triggerIndexAfterCommit(d.getId());

            // 清空缓存
            permissionService.evictAllDocCaches();

            // 返回文档详情
            return detail(d.getId(), userId, role);
        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }
    }

    public DocDetailVO detail(Long id, Long userId, String role) {
        Document d = requireDoc(id);
        permissionService.checkCanReadDoc(userId, role, d);
        // 只自增浏览数，不要整对象 updateById：否则一旦期间有保存操作，
        // 这里会把旧标题/旧正文写回去，造成“刚保存的内容又没了”
        int browseCount = (d.getBrowseCount() == null ? 0 : d.getBrowseCount()) + 1;
        documentMapper.update(null, new LambdaUpdateWrapper<Document>()
                .eq(Document::getId, id)
                .setSql("browse_count = IFNULL(browse_count, 0) + 1"));
        d.setBrowseCount(browseCount);
        // 写入浏览日志（失败不影响主流程）
        try {
            BrowseLog logEntry = new BrowseLog();
            logEntry.setDocId(id);
            logEntry.setUserId(userId);
            logEntry.setCreateTime(LocalDateTime.now());
            browseLogMapper.insert(logEntry);
        } catch (Exception e) {
            log.warn("记录浏览日志失败 docId={}: {}", id, e.getMessage());
        }
        // 记录个人阅读足迹（用于个人中心"我的足迹"），失败不影响主流程
        try {
            profileService.recordFootprint(userId, id);
        } catch (Exception e) {
            log.warn("记录足迹失败 docId={}: {}", id, e.getMessage());
        }
        return toDetailVO(d);
    }

    @Transactional(rollbackFor = Exception.class)
    public DocDetailVO update(Long id, DocUpdateRequest req, Long userId, String role) {
        Document d = requireDoc(id);
        permissionService.checkCanEditDoc(userId, role, d);

        DocVersion v = new DocVersion();
        v.setDocId(id);
        v.setVersionNo(nextVersionNo(id));
        v.setTitleSnapshot(d.getTitle());
        v.setContentSnapshot(d.getContent());
        v.setEditorId(userId);
        docVersionMapper.insert(v);

        if (req.getTitle() != null) d.setTitle(req.getTitle());
        if (req.getContent() != null) d.setContent(req.getContent());
        d.setEsIndexed(0);
        // 表已去掉 ON UPDATE CURRENT_TIMESTAMP，这里手动维护 update_time，
        // 保证"真改文档"时刷新时间，而浏览自增（detail）不会再误刷它
        d.setUpdateTime(LocalDateTime.now());
        documentMapper.updateById(d);
        tagService.saveDocTags(id, req.getTags());
        // 必须等事务提交后再触发异步索引：update() 带 @Transactional，
        // 事务未提交时异步线程查到的还是旧标题/旧正文，索引完回写就会覆盖刚保存的内容
        triggerIndexAfterCommit(id);
        return detail(id, userId, role);
    }

    public void delete(Long id, Long userId, String role) {
        Document d = requireDoc(id);
        permissionService.checkCanEditDoc(userId, role, d);
        documentMapper.deleteById(id);
        elasticsearchService.deleteByDocId(id);
        if (d.getStorageKey() != null) {
            storageService.delete(d.getStorageKey());
        }
        permissionService.evictAllDocCaches();
    }

    public void reindex(Long id, Long userId, String role) {
        Document d = requireDoc(id);
        permissionService.checkCanEditDoc(userId, role, d);
        d.setEsIndexed(0);
        documentMapper.updateById(d);
        triggerIndexAfterCommit(id);
    }

    /**
     * 当前存在事务时，等事务提交完成后再触发异步索引；没有事务则立即触发。
     * 这样可以保证异步线程能读到已提交的最新文档内容。
     */
    private void triggerIndexAfterCommit(Long docId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    docParsePipeline.indexDocument(docId);
                }
            });
        } else {
            docParsePipeline.indexDocument(docId);
        }
    }

    public PageResult<DocVO> listByDirectory(Long spaceId, Long directoryId, int page, int size, Long userId, String role) {
        Space space;
        if (directoryId != null && directoryId > 0) {
            Directory dir = directoryMapper.selectById(directoryId);
            if (dir == null) throw new BusinessException(404, "目录不存在");
            space = requireSpace(dir.getSpaceId());
        } else {
            // 未分类视图：directoryId 为 0 或空，按 spaceId 校验权限并列出未归档文档
            if (spaceId == null) throw new BusinessException(400, "spaceId 不能为空");
            space = requireSpace(spaceId);
        }
        permissionService.checkCanReadSpace(userId, role, space);

        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<Document>()
                .orderByDesc(Document::getUpdateTime);
        if (directoryId != null && directoryId > 0) {
            wrapper.eq(Document::getDirectoryId, directoryId);
        } else {
            final Long sid = space.getId();
            wrapper.eq(Document::getSpaceId, sid)
                    .and(w -> w.isNull(Document::getDirectoryId).or().eq(Document::getDirectoryId, 0));
        }
        Page<Document> p = documentMapper.selectPage(new Page<>(page, size), wrapper);
        List<DocVO> list = p.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        PageResult<DocVO> r = new PageResult<>();
        r.setList(list);
        r.setTotal(p.getTotal());
        r.setPage((int) p.getCurrent());
        r.setSize((int) p.getSize());
        r.setPages(p.getPages());
        return r;
    }

    //获取最新update的文档列表
    public List<DocVO> recent(Long userId, String role) {
        Set<Long> accessible = permissionService.getAccessibleDocIds(userId, role);
        if (accessible.isEmpty()) return List.of();
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .in(Document::getId, accessible)
                        .orderByDesc(Document::getUpdateTime)
                        .last("limit 10"));
        return docs.stream().map(this::toVO).collect(Collectors.toList());
    }

    /**
     * 热门推荐：按浏览量倒序取 top N，过滤无权限文档
     */
    public List<DocVO> hot(Long userId, String role, int limit) {
        Set<Long> accessible = permissionService.getAccessibleDocIds(userId, role);
        if (accessible.isEmpty()) return List.of();
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .in(Document::getId, accessible)
                        .orderByDesc(Document::getBrowseCount)
                        .last("limit " + limit));
        return docs.stream().map(this::toVO).collect(Collectors.toList());
    }

    public List<DocVersionVO> versions(Long id, Long userId, String role) {
        Document d = requireDoc(id);
        permissionService.checkCanReadDoc(userId, role, d);
        List<DocVersion> list = docVersionMapper.selectList(
                new LambdaQueryWrapper<DocVersion>()
                        .eq(DocVersion::getDocId, id)
                        .orderByDesc(DocVersion::getVersionNo));
        return list.stream().map(v -> {
            DocVersionVO vo = new DocVersionVO();
            BeanUtils.copyProperties(v, vo);
            if (v.getEditorId() != null) {
                User u = userMapper.selectById(v.getEditorId());
                vo.setEditorName(u != null ? u.getRealName() : null);
            }
            return vo;
        }).collect(Collectors.toList());
    }


    /**
     * =========================================================================================
     *以下下是私有方法
     */

    private int nextVersionNo(Long docId) {
        Long count = docVersionMapper.selectCount(
                new LambdaQueryWrapper<DocVersion>().eq(DocVersion::getDocId, docId));
        return (count == null ? 0 : count.intValue()) + 1;
    }

    private Space requireSpace(Long id) {
        Space s = spaceMapper.selectById(id);
        if (s == null) throw new BusinessException(404, "空间不存在");
        return s;
    }

    private Document requireDoc(Long id) {
        Document d = documentMapper.selectById(id);
        if (d == null) throw new BusinessException(404, "文档不存在");
        return d;
    }

    private DocVO toVO(Document d) {
        DocVO vo = new DocVO();
        BeanUtils.copyProperties(d, vo);
        Space s = spaceMapper.selectById(d.getSpaceId());
        vo.setSpaceName(s != null ? s.getName() : null);
        Directory dir = directoryMapper.selectById(d.getDirectoryId());
        vo.setDirectoryName(dir != null ? dir.getName() : null);
        if (d.getCreatorId() != null) {
            User u = userMapper.selectById(d.getCreatorId());
            vo.setCreatorName(u != null ? u.getRealName() : null);
        }
        // 实时统计该文档被收藏的次数（不做冗余字段，避免加/减收藏时漂移）
        Long favCount = userFavoriteMapper.selectCount(
                new LambdaQueryWrapper<UserFavorite>().eq(UserFavorite::getDocId, d.getId()));
        vo.setFavoriteCount(favCount == null ? 0 : favCount.intValue());
        vo.setTags(tagService.getTagNamesByDocId(d.getId()));
        return vo;
    }

    private DocDetailVO toDetailVO(Document d) {
        DocDetailVO vo = new DocDetailVO();
        BeanUtils.copyProperties(toVO(d), vo);
        String content;
        if ("ONLINE_MD".equals(d.getContentType())) {
            content = d.getContent();
        } else {
            // UPLOADED 类型：从 MinIO 下载 + Tika 解析
            content = extractContentFromStorage(d);
        }
        vo.setContent(content);
        return vo;
    }

    private String extractContentFromStorage(Document d) {
        try (java.io.InputStream is = storageService.download(d.getStorageKey())) {
            org.apache.tika.parser.AutoDetectParser parser = new org.apache.tika.parser.AutoDetectParser();
            org.apache.tika.sax.BodyContentHandler handler = new org.apache.tika.sax.BodyContentHandler(-1);
            parser.parse(is, handler, new org.apache.tika.metadata.Metadata(), new org.apache.tika.parser.ParseContext());
            return handler.toString();
        } catch (Exception e) {
            log.error("解析上传文档失败 id={}: {}", d.getId(), e.getMessage());
            return "(文件内容解析失败：" + e.getMessage() + ")";
        }
    }

    private String ext(String filename) {
        if (filename == null) return null;
        int i = filename.lastIndexOf('.');
        return i < 0 ? null : filename.substring(i + 1).toLowerCase();
    }
}

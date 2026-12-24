package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.DirectoryCreateRequest;
import com.example.kb.dto.DirectoryVO;
import com.example.kb.entity.Directory;
import com.example.kb.entity.Document;
import com.example.kb.entity.Space;
import com.example.kb.mapper.DirectoryMapper;
import com.example.kb.mapper.DocTagMapper;
import com.example.kb.mapper.DocVersionMapper;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.mapper.SpaceMapper;
import com.example.kb.service.ElasticsearchService;
import com.example.kb.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
/*
已检查
*/
public class DirectoryService {

    private final DirectoryMapper directoryMapper;
    private final SpaceMapper spaceMapper;
    private final PermissionService permissionService;
    private final DocumentMapper documentMapper;
    private final DocVersionMapper docVersionMapper;
    private final DocTagMapper docTagMapper;
    private final ElasticsearchService elasticsearchService;
    private final StorageService storageService;

    public List<DirectoryVO> tree(Long spaceId, Long userId, String role) {
        Space space = spaceMapper.selectById(spaceId);
        if (space == null) throw new BusinessException(404, "空间不存在");
        permissionService.checkCanReadSpace(userId, role, space);

        List<Directory> dirs = directoryMapper.selectList(
                new LambdaQueryWrapper<Directory>()
                        .eq(Directory::getSpaceId, spaceId)
                        .orderByAsc(Directory::getSortOrder)
                        .orderByAsc(Directory::getId));
        Map<Long, DirectoryVO> map = new LinkedHashMap<>();
        for (Directory d : dirs) {
            map.put(d.getId(), toVO(d));
        }
        List<DirectoryVO> roots = new ArrayList<>();
        for (DirectoryVO v : map.values()) {
            Long pid = v.getParentId();
            if (pid == null || pid == 0L || !map.containsKey(pid)) {
                roots.add(v);
            } else {
                map.get(pid).getChildren().add(v);
            }
        }
        return roots;
    }

    public DirectoryVO create(DirectoryCreateRequest req, Long userId, String role) {
        Space space = spaceMapper.selectById(req.getSpaceId());
        if (space == null) throw new BusinessException(404, "空间不存在");
        permissionService.checkCanManageSpace(userId, role, space);
        Directory d = new Directory();
        d.setSpaceId(req.getSpaceId());
        d.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        d.setName(req.getName());
        d.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        directoryMapper.insert(d);
        return toVO(d);
    }

    public DirectoryVO rename(Long id, String name, Long userId, String role) {
        //目录id---->目录
        Directory d = require(id);

        //空间id---->空间
        Space space = spaceMapper.selectById(d.getSpaceId());

        //断言式校验（Assert-style Check / Guard Method），有时也叫防御式检查
        permissionService.checkCanManageSpace(userId, role, space);
        d.setName(name);
        directoryMapper.updateById(d);
        return toVO(d);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long userId, String role) {
        Directory d = require(id);
        Space space = spaceMapper.selectById(d.getSpaceId());
        permissionService.checkCanManageSpace(userId, role, space);

        // 1. 递归收集自身 + 所有子目录
        List<Long> dirIds = new ArrayList<>();
        dirIds.add(id);
        collectChildren(id, dirIds);

        // 2. 找出这些目录下的所有文档
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .in(Document::getDirectoryId, dirIds));

        // 3. 逐个清理文档关联的外部资源
        for (Document doc : docs) {
            // ES 索引
            elasticsearchService.deleteByDocId(doc.getId());
            // MinIO 文件
            if (doc.getStorageKey() != null) {
                storageService.delete(doc.getStorageKey());
            }
            // 版本历史
            docVersionMapper.delete(new LambdaQueryWrapper<com.example.kb.entity.DocVersion>()
                    .eq(com.example.kb.entity.DocVersion::getDocId, doc.getId()));
            // 标签关联
            docTagMapper.delete(new LambdaQueryWrapper<com.example.kb.entity.DocTag>()
                    .eq(com.example.kb.entity.DocTag::getDocId, doc.getId()));
        }

        // 4. 批量逻辑删除文档（@TableLogic 自动走逻辑删）
        if (!docs.isEmpty()) {
            documentMapper.delete(new LambdaQueryWrapper<Document>()
                    .in(Document::getId, docs.stream().map(Document::getId).toList()));
        }

        // 5. 批量逻辑删除所有子目录 + 自身
        directoryMapper.delete(new LambdaQueryWrapper<Directory>()
                .in(Directory::getId, dirIds));

        // 6. 清权限缓存
        permissionService.evictAllDocCaches();
    }


    /**
     * =========================================================================================
    *以下下是私有方法
     */

    private void collectChildren(Long parentId, List<Long> result) {
        List<Directory> children = directoryMapper.selectList(
                new LambdaQueryWrapper<Directory>()
                        .eq(Directory::getParentId, parentId));
        for (Directory child : children) {
            result.add(child.getId());
            collectChildren(child.getId(), result);
        }
    }

    private Directory require(Long id) {
        Directory d = directoryMapper.selectById(id);
        if (d == null) throw new BusinessException(404, "目录不存在");
        return d;
    }

    private DirectoryVO toVO(Directory d) {
        DirectoryVO vo = new DirectoryVO();
        BeanUtils.copyProperties(d, vo);
        vo.setChildren(new ArrayList<>());
        return vo;
    }
}
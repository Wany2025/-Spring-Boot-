package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.enums.RoleEnum;
import com.example.kb.common.enums.VisibilityEnum;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.config.CaffeineConfig;
import com.example.kb.entity.Document;
import com.example.kb.entity.Space;
import com.example.kb.entity.SpaceMember;
import com.example.kb.entity.User;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.mapper.SpaceMapper;
import com.example.kb.mapper.SpaceMemberMapper;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final SpaceMapper spaceMapper;
    private final SpaceMemberMapper spaceMemberMapper;
    private final DocumentMapper documentMapper;
    private final UserMapper userMapper;
    private final CacheManager cacheManager;


    /*
    查询可已发文的空间ID列表
     */
    public List<Long> getAccessibleSpaceIds(Long userId, String role) {
        Set<Long> ids = new HashSet<>();
        if (RoleEnum.ADMIN.name().equals(role)) {
            spaceMapper.selectList(null).forEach(s -> ids.add(s.getId()));
            return List.copyOf(ids);
        }
        // 当前用户的部门（用于 DEPT 类型空间判断）
        User user = userMapper.selectById(userId);
        Long deptId = user == null ? null : user.getDeptId();
        // 自己创建的空间
        spaceMapper.selectList(new LambdaQueryWrapper<Space>().eq(Space::getOwnerId, userId))
                .forEach(s -> ids.add(s.getId()));
        // 作为成员加入的空间
        spaceMemberMapper.selectList(new LambdaQueryWrapper<SpaceMember>().eq(SpaceMember::getUserId, userId))
                .forEach(m -> ids.add(m.getSpaceId()));
        // 公开空间
        spaceMapper.selectList(new LambdaQueryWrapper<Space>().eq(Space::getVisibility, VisibilityEnum.PUBLIC.getCode()))
                .forEach(s -> ids.add(s.getId()));
        // 部门内空间
        // - OWNER（空间主）：能看所有部门的 DEPT 空间
        // - 其它角色：只能看自己部门的 DEPT 空间
        if (RoleEnum.OWNER.name().equals(role)) {
            spaceMapper.selectList(new LambdaQueryWrapper<Space>()
                            .eq(Space::getVisibility, VisibilityEnum.DEPT.getCode()))
                    .forEach(s -> ids.add(s.getId()));
        } else if (deptId != null) {
            spaceMapper.selectList(new LambdaQueryWrapper<Space>()
                            .eq(Space::getVisibility, VisibilityEnum.DEPT.getCode())
                            .eq(Space::getDeptId, deptId))
                    .forEach(s -> ids.add(s.getId()));
        }
        return List.copyOf(ids);
    }



    /*
    查询可已发文的文档ID列表
     */
    @Cacheable(cacheNames = CaffeineConfig.CACHE_ACCESSIBLE_DOC_IDS, key = "#userId")
    public Set<Long> getAccessibleDocIds(Long userId, String role) {
        List<Long> spaceIds = getAccessibleSpaceIds(userId, role);
        if (spaceIds.isEmpty()) {
            return Set.of();
        }
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>().in(Document::getSpaceId, spaceIds));
        return docs.stream().map(Document::getId).collect(

                Collectors.toSet());
    }

    @CacheEvict(cacheNames = CaffeineConfig.CACHE_ACCESSIBLE_DOC_IDS, key = "#userId")
    public void evictUserCache(Long userId) {
        // 清除指定用户的可访问文档缓存
    }

    public void evictAllDocCaches() {
        Cache cache = cacheManager.getCache(CaffeineConfig.CACHE_ACCESSIBLE_DOC_IDS);
        if (cache != null) {
            cache.clear();
        }
    }

    public boolean canReadSpace(Long userId, String role, Space space) {
        if (space == null) return false;
        if (RoleEnum.ADMIN.name().equals(role)) return true;
        if (space.getOwnerId().equals(userId)) return true;
        if (VisibilityEnum.PUBLIC.getCode() == space.getVisibility()) return true;
        // DEPT 类型空间：OWNER 能看所有部门；其它人仅同部门可读
        if (VisibilityEnum.DEPT.getCode() == space.getVisibility()
                && space.getDeptId() != null) {
            if (RoleEnum.OWNER.name().equals(role)) {
                return true;
            }
            User user = userMapper.selectById(userId);
            if (user != null && space.getDeptId().equals(user.getDeptId())) {
                return true;
            }
        }
        Long count = spaceMemberMapper.selectCount(
                new LambdaQueryWrapper<SpaceMember>()
                        .eq(SpaceMember::getSpaceId, space.getId())
                        .eq(SpaceMember::getUserId, userId));
        return count != null && count > 0;
    }

    public void checkCanReadSpace(Long userId, String role, Space space) {
        if (!canReadSpace(userId, role, space)) {
            throw new BusinessException(403, "无权访问该空间");
        }
    }

    public boolean canManageSpace(Long userId, String role, Space space) {
        if (space == null) return false;
        return RoleEnum.ADMIN.name().equals(role) || space.getOwnerId().equals(userId);
    }

    public void checkCanManageSpace(Long userId, String role, Space space) {
        if (!canManageSpace(userId, role, space)) {
            throw new BusinessException(403, "无权管理该空间");
        }
    }

    public boolean canReadDoc(Long userId, String role, Document doc) {
        if (doc == null) return false;
        Space space = spaceMapper.selectById(doc.getSpaceId());
        return canReadSpace(userId, role, space);
    }

    public void checkCanReadDoc(Long userId, String role, Document doc) {
        if (!canReadDoc(userId, role, doc)) {
            throw new BusinessException(403, "无权访问该文档");
        }
    }

    public boolean canEditDoc(Long userId, String role, Document doc) {
        if (doc == null) return false;
        if (RoleEnum.ADMIN.name().equals(role)) return true;
        if (doc.getCreatorId() != null && doc.getCreatorId().equals(userId)) return true;
        Space space = spaceMapper.selectById(doc.getSpaceId());
        return space != null && space.getOwnerId().equals(userId);
    }

    public void checkCanEditDoc(Long userId, String role, Document doc) {
        if (!canEditDoc(userId, role, doc)) {
            throw new BusinessException(403, "无权编辑该文档");
        }
    }
}

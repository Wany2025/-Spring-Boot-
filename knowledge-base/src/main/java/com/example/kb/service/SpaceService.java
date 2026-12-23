package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.enums.VisibilityEnum;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.SpaceCreateRequest;
import com.example.kb.dto.SpaceVO;
import com.example.kb.dto.UserVO;
import com.example.kb.entity.Document;
import com.example.kb.entity.Space;
import com.example.kb.entity.SpaceMember;
import com.example.kb.entity.User;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.mapper.SpaceMapper;
import com.example.kb.mapper.SpaceMemberMapper;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SpaceService {

    private final SpaceMapper spaceMapper;
    private final SpaceMemberMapper spaceMemberMapper;
    private final DocumentMapper documentMapper;
    private final UserMapper userMapper;
    private final PermissionService permissionService;
    private final ElasticsearchService elasticsearchService;

    public List<SpaceVO> list(Long userId, String role) {
        List<Long> ids = permissionService.getAccessibleSpaceIds(userId, role);
        if (ids.isEmpty()) return List.of();
        List<Space> spaces = spaceMapper.selectBatchIds(ids);
        spaces.sort((a, b) -> {
            if (a.getUpdateTime() == null) return 1;
            if (b.getUpdateTime() == null) return -1;
            return b.getUpdateTime().compareTo(a.getUpdateTime());
        });
        return spaces.stream().map(this::toVO).collect(Collectors.toList());
    }

    public SpaceVO detail(Long id, Long userId, String role) {
        Space space = requireSpace(id);
        permissionService.checkCanReadSpace(userId, role, space);
        return toVO(space);
    }

    public SpaceVO create(SpaceCreateRequest req, Long userId) {
        Space s = new Space();
        s.setName(req.getName());
        s.setDescription(req.getDescription());
        s.setVisibility(req.getVisibility() == null ? VisibilityEnum.PRIVATE.getCode() : req.getVisibility());
        s.setOwnerId(userId);
        spaceMapper.insert(s);
        permissionService.evictAllDocCaches();
        return toVO(s);
    }

    public SpaceVO update(Long id, SpaceCreateRequest req, Long userId, String role) {
        Space s = requireSpace(id);
        permissionService.checkCanManageSpace(userId, role, s);
        if (req.getName() != null) s.setName(req.getName());
        if (req.getDescription() != null) s.setDescription(req.getDescription());
        if (req.getVisibility() != null) s.setVisibility(req.getVisibility());
        spaceMapper.updateById(s);
        return toVO(s);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long userId, String role) {
        Space s = requireSpace(id);
        permissionService.checkCanManageSpace(userId, role, s);
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>().eq(Document::getSpaceId, id));
        for (Document d : docs) {
            documentMapper.deleteById(d.getId());
            elasticsearchService.deleteByDocId(d.getId());
        }
        spaceMapper.deleteById(id);
        permissionService.evictAllDocCaches();
    }

    public List<UserVO> members(Long spaceId, Long userId, String role) {
        Space s = requireSpace(spaceId);
        permissionService.checkCanReadSpace(userId, role, s);
        if (VisibilityEnum.PUBLIC.getCode() == s.getVisibility()) {
            return userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getStatus, 1))
                    .stream().map(AuthService::toVO).collect(Collectors.toList());
        }
        Set<Long> uids = spaceMemberMapper.selectList(
                        new LambdaQueryWrapper<SpaceMember>().eq(SpaceMember::getSpaceId, spaceId))
                .stream().map(SpaceMember::getUserId).collect(Collectors.toSet());
        uids.add(s.getOwnerId());
        return userMapper.selectBatchIds(uids).stream().map(AuthService::toVO).collect(Collectors.toList());
    }

    public void addMember(Long spaceId, Long memberUserId, Long userId, String role) {
        Space s = requireSpace(spaceId);
        permissionService.checkCanManageSpace(userId, role, s);
        Long exists = spaceMemberMapper.selectCount(
                new LambdaQueryWrapper<SpaceMember>()
                        .eq(SpaceMember::getSpaceId, spaceId)
                        .eq(SpaceMember::getUserId, memberUserId));
        if (exists != null && exists > 0) return;
        SpaceMember m = new SpaceMember();
        m.setSpaceId(spaceId);
        m.setUserId(memberUserId);
        spaceMemberMapper.insert(m);
        permissionService.evictUserCache(memberUserId);
    }

    public void removeMember(Long spaceId, Long memberUserId, Long userId, String role) {
        Space s = requireSpace(spaceId);
        permissionService.checkCanManageSpace(userId, role, s);
        if (s.getOwnerId().equals(memberUserId)) {
            throw new BusinessException(400, "不能移除空间所有者");
        }
        spaceMemberMapper.delete(new LambdaQueryWrapper<SpaceMember>()
                .eq(SpaceMember::getSpaceId, spaceId)
                .eq(SpaceMember::getUserId, memberUserId));
        permissionService.evictUserCache(memberUserId);
    }

    private Space requireSpace(Long id) {
        Space s = spaceMapper.selectById(id);
        if (s == null) throw new BusinessException(404, "空间不存在");
        return s;
    }

    private SpaceVO toVO(Space s) {
        SpaceVO vo = new SpaceVO();
        BeanUtils.copyProperties(s, vo);
        User owner = userMapper.selectById(s.getOwnerId());
        vo.setOwnerName(owner != null ? owner.getRealName() : null);
        long mc;
        if (VisibilityEnum.PUBLIC.getCode() == s.getVisibility()) {
            Long total = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getStatus, 1));
            mc = total == null ? 0L : total;
        } else {
            Set<Long> memberUserIds = spaceMemberMapper.selectList(
                            new LambdaQueryWrapper<SpaceMember>().eq(SpaceMember::getSpaceId, s.getId()))
                    .stream().map(SpaceMember::getUserId).collect(Collectors.toSet());
            mc = memberUserIds.size();
            if (!memberUserIds.contains(s.getOwnerId())) mc += 1;
        }
        vo.setMemberCount(mc);
        Long dc = documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().eq(Document::getSpaceId, s.getId()));
        vo.setDocCount(dc == null ? 0L : dc);
        return vo;
    }
}
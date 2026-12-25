package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.kb.common.PageResult;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.AdminDashboardVO;
import com.example.kb.dto.AdminUserVO;
import com.example.kb.entity.Document;
import com.example.kb.entity.Space;
import com.example.kb.entity.User;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.mapper.SpaceMapper;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserMapper userMapper;
    private final SpaceMapper spaceMapper;
    private final DocumentMapper documentMapper;
    private final PasswordEncoder passwordEncoder;

    // ============ Dashboard ============

    public AdminDashboardVO dashboard() {
        AdminDashboardVO vo = new AdminDashboardVO();
        vo.setUserCount(userMapper.selectCount(null));
        vo.setSpaceCount(spaceMapper.selectCount(null));
        vo.setDocCount(documentMapper.selectCount(null));

        // 总浏览量
        List<Document> allDocs = documentMapper.selectList(null);
        int totalBrowse = allDocs.stream()
                .mapToInt(d -> d.getBrowseCount() == null ? 0 : d.getBrowseCount())
                .sum();
        vo.setTotalBrowseCount(totalBrowse);

        // 近 7 天新增文档
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        vo.setNewDocs7d(documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().ge(Document::getCreateTime, weekAgo)));

        // 索引失败文档
        vo.setFailedIndexDocs(documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().eq(Document::getEsIndexed, 2)));

        // 近 7 天趋势
        vo.setDocTrend7d(buildDocTrend());

        // 热门关键词词云
        vo.setHotWords(buildHotWords());

        return vo;
    }

    private List<Map<String, Object>> buildDocTrend() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            LocalDateTime start = day.atStartOfDay();
            LocalDateTime end = day.plusDays(1).atStartOfDay();
            long count = documentMapper.selectCount(
                    new LambdaQueryWrapper<Document>()
                            .ge(Document::getCreateTime, start)
                            .lt(Document::getCreateTime, end));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", day.format(fmt));
            m.put("count", count);
            result.add(m);
        }
        return result;
    }

    /**
     * 基于文档标题分词生成简易词云。
     * 真实项目应接 ES term aggregation，这里直接从 MySQL 标题做简易分词。
     */
    private List<Map<String, Object>> buildHotWords() {
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .select(Document::getTitle)
                        .orderByDesc(Document::getBrowseCount)
                        .last("limit 200"));
        // 简易分词：按空格/标点切
        Map<String, Integer> freq = new HashMap<>();
        for (Document d : docs) {
            if (d.getTitle() == null) continue;
            String[] parts = d.getTitle().split("[\\s\\p{Punct}，。、；：“”‘’【】（）()\\[\\]{}·]+");
            for (String p : parts) {
                p = p.trim();
                if (p.length() < 2) continue;
                freq.merge(p, 1, Integer::sum);
            }
        }
        return freq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(50)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("value", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    // ============ 用户管理 ============

    public PageResult<AdminUserVO> listUsers(int page, int size, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getRealName, keyword)
                    .or().like(User::getEmail, keyword));
        }
        Page<User> p = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<AdminUserVO> list = p.getRecords().stream().map(this::toUserVO).collect(Collectors.toList());
        PageResult<AdminUserVO> result = new PageResult<>();
        result.setList(list);
        result.setTotal(p.getTotal());
        result.setPage((int) p.getCurrent());
        result.setSize((int) p.getSize());
        result.setPages(p.getPages());
        return result;
    }

    public void toggleStatus(Long userId, int status, Long currentUserId) {
        if (userId.equals(currentUserId)) {
            throw new BusinessException("不能禁用自己的账号");
        }
        User u = requireUser(userId);
        if ("ADMIN".equals(u.getRole())) {
            throw new BusinessException("不能禁用管理员账号");
        }
        u.setStatus(status);
        userMapper.updateById(u);
    }

    public void resetPassword(Long userId, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("新密码至少 6 位");
        }
        User u = requireUser(userId);
        u.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(u);
    }

    public void updateRole(Long userId, String role, Long currentUserId) {
        if (userId.equals(currentUserId)) {
            throw new BusinessException("不能修改自己的角色");
        }
        if (!List.of("ADMIN", "OWNER", "MEMBER").contains(role)) {
            throw new BusinessException("非法角色");
        }
        User u = requireUser(userId);
        u.setRole(role);
        userMapper.updateById(u);
    }

    private User requireUser(Long id) {
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException("用户不存在");
        return u;
    }

    private AdminUserVO toUserVO(User u) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setRealName(u.getRealName());
        vo.setEmail(u.getEmail());
        // 兜底：老用户 avatar 为空时回退到默认头像
        vo.setAvatar(u.getAvatar() == null || u.getAvatar().isBlank()
                ? "/images/default-avatar.png" : u.getAvatar());
        vo.setRole(u.getRole());
        vo.setStatus(u.getStatus());
        vo.setCreateTime(u.getCreateTime());
        vo.setUpdateTime(u.getUpdateTime());
        return vo;
    }
}

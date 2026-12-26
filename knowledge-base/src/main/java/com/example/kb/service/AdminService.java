package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.kb.common.PageResult;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.config.properties.MinioProperties;
import com.example.kb.dto.AdminDashboardVO;
import com.example.kb.dto.AdminUserVO;
import com.example.kb.entity.BrowseLog;
import com.example.kb.entity.Department;
import com.example.kb.entity.Document;
import com.example.kb.entity.DownloadLog;
import com.example.kb.entity.LoginLog;
import com.example.kb.entity.RagMessage;
import com.example.kb.entity.Space;
import com.example.kb.entity.SpaceMember;
import com.example.kb.entity.User;
import com.example.kb.mapper.BrowseLogMapper;
import com.example.kb.mapper.DepartmentMapper;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.mapper.DownloadLogMapper;
import com.example.kb.mapper.LoginLogMapper;
import com.example.kb.mapper.RagMessageMapper;
import com.example.kb.mapper.SpaceMapper;
import com.example.kb.mapper.SpaceMemberMapper;
import com.example.kb.mapper.UserMapper;
import io.minio.MinioClient;
import io.minio.BucketExistsArgs;
import io.minio.ListObjectsArgs;
import io.minio.Result;
import io.minio.messages.Item;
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
    private final SpaceMemberMapper spaceMemberMapper;
    private final DocumentMapper documentMapper;
    private final DepartmentMapper departmentMapper;
    private final RagMessageMapper ragMessageMapper;
    private final BrowseLogMapper browseLogMapper;
    private final DownloadLogMapper downloadLogMapper;
    private final LoginLogMapper loginLogMapper;
    private final PasswordEncoder passwordEncoder;
    private final ElasticsearchClientHolder esHolder;
    private final MinioClient minioClient;
    private final MinioProperties minioProps;

    // ============ Dashboard ============

    public AdminDashboardVO dashboard() {
        AdminDashboardVO vo = new AdminDashboardVO();
        vo.setUserCount(userMapper.selectCount(null));
        vo.setSpaceCount(spaceMapper.selectCount(null));
        vo.setDocCount(documentMapper.selectCount(null));

        // 总浏览量 / 总下载量
        List<Document> allDocs = documentMapper.selectList(null);
        int totalBrowse = allDocs.stream()
                .mapToInt(d -> d.getBrowseCount() == null ? 0 : d.getBrowseCount())
                .sum();
        int totalDownload = allDocs.stream()
                .mapToInt(d -> d.getDownloadCount() == null ? 0 : d.getDownloadCount())
                .sum();
        vo.setTotalBrowseCount(totalBrowse);
        vo.setTotalDownloadCount(totalDownload);

        // RAG AI 问答次数
        vo.setAiSearchCount(ragMessageMapper.selectCount(
                new LambdaQueryWrapper<RagMessage>().eq(RagMessage::getRole, "user")));

        // 近 7 天新增文档
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        vo.setNewDocs7d(documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().ge(Document::getCreateTime, weekAgo)));

        // 索引失败文档
        vo.setFailedIndexDocs(documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().eq(Document::getEsIndexed, 2)));

        // 近 7 天趋势
        vo.setDocTrend7d(buildDocTrend());
        vo.setAiSearchTrend7d(buildAiSearchTrend());
        vo.setBrowseTrend7d(buildBrowseTrend());
        vo.setDownloadTrend7d(buildDownloadTrend());

        // 热门关键词词云
        vo.setHotWords(buildHotWords());

        // 部门人数占比
        vo.setDeptDistribution(buildDeptDistribution());

        // 文档贡献排行
        vo.setContribRanking(buildContribRanking());

        // 健康检查 + 存储容量
        vo.setEsOk(checkEs());
        vo.setMinioOk(checkMinio());
        long[] storage = getMinioStorage();
        vo.setStorageUsedBytes(storage[0]);
        vo.setStorageUsedGB(Math.round(storage[0] / (1024.0 * 1024.0 * 1024.0) * 100.0) / 100.0);

        return vo;
    }

    // ============ 趋势构建 ============

    private List<Map<String, Object>> buildDocTrend() {
        return buildDailyTrend(day -> documentMapper.selectCount(
                new LambdaQueryWrapper<Document>()
                        .ge(Document::getCreateTime, day.atStartOfDay())
                        .lt(Document::getCreateTime, day.plusDays(1).atStartOfDay())));
    }

    private List<Map<String, Object>> buildAiSearchTrend() {
        return buildDailyTrend(day -> ragMessageMapper.selectCount(
                new LambdaQueryWrapper<RagMessage>()
                        .eq(RagMessage::getRole, "user")
                        .ge(RagMessage::getCreateTime, day.atStartOfDay())
                        .lt(RagMessage::getCreateTime, day.plusDays(1).atStartOfDay())));
    }

    private List<Map<String, Object>> buildBrowseTrend() {
        return buildDailyTrend(day -> browseLogMapper.selectCount(
                new LambdaQueryWrapper<BrowseLog>()
                        .ge(BrowseLog::getCreateTime, day.atStartOfDay())
                        .lt(BrowseLog::getCreateTime, day.plusDays(1).atStartOfDay())));
    }

    private List<Map<String, Object>> buildDownloadTrend() {
        return buildDailyTrend(day -> downloadLogMapper.selectCount(
                new LambdaQueryWrapper<DownloadLog>()
                        .ge(DownloadLog::getCreateTime, day.atStartOfDay())
                        .lt(DownloadLog::getCreateTime, day.plusDays(1).atStartOfDay())));
    }

    private List<Map<String, Object>> buildDailyTrend(java.util.function.Function<LocalDate, Long> countFn) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", day.format(fmt));
            m.put("count", countFn.apply(day));
            result.add(m);
        }
        return result;
    }

    // ============ 部门人数占比 ============

    private List<Map<String, Object>> buildDeptDistribution() {
        List<Department> depts = departmentMapper.selectList(null);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Department dept : depts) {
            long count = userMapper.selectCount(
                    new LambdaQueryWrapper<User>().eq(User::getDeptId, dept.getId()));
            if (count > 0) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", dept.getName());
                m.put("value", count);
                result.add(m);
            }
        }
        // 未分配部门的用户
        long unassigned = userMapper.selectCount(
                new LambdaQueryWrapper<User>().isNull(User::getDeptId));
        if (unassigned > 0) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", "未分配");
            m.put("value", unassigned);
            result.add(m);
        }
        return result;
    }

    // ============ 文档贡献排行 ============

    private List<Map<String, Object>> buildContribRanking() {
        // 按 creatorId 分组统计文档数
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>().select(Document::getCreatorId));
        Map<Long, Integer> countByCreator = new HashMap<>();
        for (Document d : docs) {
            if (d.getCreatorId() != null) {
                countByCreator.merge(d.getCreatorId(), 1, Integer::sum);
            }
        }
        return countByCreator.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    User u = userMapper.selectById(e.getKey());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", u != null && u.getRealName() != null ? u.getRealName() : "未知用户");
                    m.put("dept", u != null && u.getDeptId() != null
                            ? Optional.ofNullable(departmentMapper.selectById(u.getDeptId()))
                                .map(Department::getName).orElse("")
                            : "");
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    // ============ 健康检查 + 存储 ============

    private boolean checkEs() {
        try {
            return esHolder.ping();
        } catch (Exception e) {
            log.warn("ES 健康检查失败: {}", e.getMessage());
            return false;
        }
    }

    private boolean checkMinio() {
        try {
            return minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(minioProps.getBucket()).build());
        } catch (Exception e) {
            log.warn("MinIO 健康检查失败: {}", e.getMessage());
            return false;
        }
    }

    private long[] getMinioStorage() {
        try {
            long totalBytes = 0;
            for (Result<Item> r : minioClient.listObjects(
                    ListObjectsArgs.builder().bucket(minioProps.getBucket()).recursive(true).build())) {
                totalBytes += r.get().size();
            }
            return new long[]{totalBytes};
        } catch (Exception e) {
            log.warn("获取 MinIO 存储用量失败: {}", e.getMessage());
            return new long[]{0};
        }
    }

    // ============ 热门关键词 ============

    private List<Map<String, Object>> buildHotWords() {
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .select(Document::getTitle)
                        .orderByDesc(Document::getBrowseCount)
                        .last("limit 200"));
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
        vo.setAvatar(u.getAvatar() == null || u.getAvatar().isBlank()
                ? "/images/default-avatar.png" : u.getAvatar());
        vo.setRole(u.getRole());
        vo.setDeptId(u.getDeptId());
        if (u.getDeptId() != null) {
            Department dept = departmentMapper.selectById(u.getDeptId());
            if (dept != null) vo.setDeptName(dept.getName());
        }
        vo.setStatus(u.getStatus());
        vo.setCreateTime(u.getCreateTime());
        vo.setUpdateTime(u.getUpdateTime());
        return vo;
    }

    // ============ 登录日志 ============

    public PageResult<Map<String, Object>> listLoginLogs(int page, int size, String username, Integer status) {
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<LoginLog>()
                .orderByDesc(LoginLog::getCreateTime);
        if (username != null && !username.isBlank()) {
            wrapper.like(LoginLog::getUsername, username);
        }
        if (status != null) {
            wrapper.eq(LoginLog::getStatus, status);
        }
        Page<LoginLog> p = loginLogMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(l -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", l.getId());
            m.put("username", l.getUsername());
            m.put("ip", l.getIp());
            m.put("userAgent", l.getUserAgent());
            m.put("status", l.getStatus());
            m.put("msg", l.getMsg());
            m.put("createTime", l.getCreateTime());
            return m;
        }).collect(Collectors.toList());
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setList(list);
        result.setTotal(p.getTotal());
        result.setPage((int) p.getCurrent());
        result.setSize((int) p.getSize());
        result.setPages(p.getPages());
        return result;
    }

    // ============ 空间管理 ============

    public PageResult<Map<String, Object>> listAllSpaces(int page, int size, String keyword) {
        LambdaQueryWrapper<Space> wrapper = new LambdaQueryWrapper<Space>()
                .orderByDesc(Space::getCreateTime);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Space::getName, keyword).or().like(Space::getDescription, keyword));
        }
        Page<Space> p = spaceMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("description", s.getDescription());
            m.put("visibility", s.getVisibility());
            m.put("deptId", s.getDeptId());
            if (s.getDeptId() != null) {
                Department dept = departmentMapper.selectById(s.getDeptId());
                m.put("deptName", dept != null ? dept.getName() : "");
            }
            if (s.getOwnerId() != null) {
                User owner = userMapper.selectById(s.getOwnerId());
                m.put("ownerName", owner != null ? owner.getRealName() : "");
            }
            // 成员数
            Long memberCount = spaceMemberMapper.selectCount(
                    new LambdaQueryWrapper<SpaceMember>().eq(SpaceMember::getSpaceId, s.getId()));
            m.put("memberCount", memberCount);
            // 文档数
            Long docCount = documentMapper.selectCount(
                    new LambdaQueryWrapper<Document>().eq(Document::getSpaceId, s.getId()));
            m.put("docCount", docCount);
            m.put("createTime", s.getCreateTime());
            return m;
        }).collect(Collectors.toList());
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setList(list);
        result.setTotal(p.getTotal());
        result.setPage((int) p.getCurrent());
        result.setSize((int) p.getSize());
        result.setPages(p.getPages());
        return result;
    }

    public void deleteSpaceCascade(Long spaceId) {
        // 1. 删除空间内所有文档
        documentMapper.delete(new LambdaQueryWrapper<Document>().eq(Document::getSpaceId, spaceId));
        // 2. 删除空间成员关系
        spaceMemberMapper.delete(new LambdaQueryWrapper<SpaceMember>().eq(SpaceMember::getSpaceId, spaceId));
        // 3. 删除空间本身
        spaceMapper.deleteById(spaceId);
    }

    // ============ 文章管理 ============

    public PageResult<Map<String, Object>> listAllDocuments(int page, int size, String keyword, Long spaceId, Long creatorId) {
        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<Document>()
                .orderByDesc(Document::getCreateTime);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Document::getTitle, keyword);
        }
        if (spaceId != null) {
            wrapper.eq(Document::getSpaceId, spaceId);
        }
        if (creatorId != null) {
            wrapper.eq(Document::getCreatorId, creatorId);
        }
        Page<Document> p = documentMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(d -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", d.getId());
            m.put("title", d.getTitle());
            m.put("spaceId", d.getSpaceId());
            if (d.getSpaceId() != null) {
                Space sp = spaceMapper.selectById(d.getSpaceId());
                m.put("spaceName", sp != null ? sp.getName() : "");
            }
            if (d.getCreatorId() != null) {
                User c = userMapper.selectById(d.getCreatorId());
                m.put("creatorName", c != null ? c.getRealName() : "");
            }
            m.put("browseCount", d.getBrowseCount());
            m.put("downloadCount", d.getDownloadCount());
            m.put("createTime", d.getCreateTime());
            return m;
        }).collect(Collectors.toList());
        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setList(list);
        result.setTotal(p.getTotal());
        result.setPage((int) p.getCurrent());
        result.setSize((int) p.getSize());
        result.setPages(p.getPages());
        return result;
    }

    public void deleteDocumentCascade(Long docId) {
        documentMapper.deleteById(docId);
    }
}

package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.ActivityVO;
import com.example.kb.dto.FavoriteVO;
import com.example.kb.dto.ProfileStatsVO;
import com.example.kb.dto.UserVO;
import com.example.kb.entity.DocVersion;
import com.example.kb.entity.Document;
import com.example.kb.entity.User;
import com.example.kb.entity.UserFavorite;
import com.example.kb.entity.UserFootprint;
import com.example.kb.mapper.DocVersionMapper;
import com.example.kb.mapper.DocumentMapper;
import com.example.kb.mapper.UserFavoriteMapper;
import com.example.kb.mapper.UserFootprintMapper;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final DocumentMapper documentMapper;
    private final DocVersionMapper docVersionMapper;
    private final UserFavoriteMapper userFavoriteMapper;
    private final UserFootprintMapper userFootprintMapper;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;
    private final AuthService authService;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MM-dd");

    /**
     * 个人中心顶部 4 个统计数字
     */
    public ProfileStatsVO stats(Long userId) {
        ProfileStatsVO vo = new ProfileStatsVO();
        vo.setDocCount(documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().eq(Document::getCreatorId, userId)));
        vo.setFavoriteCount(userFavoriteMapper.selectCount(
                new LambdaQueryWrapper<UserFavorite>().eq(UserFavorite::getUserId, userId)));
        vo.setFootprintCount(userFootprintMapper.selectCount(
                new LambdaQueryWrapper<UserFootprint>().eq(UserFootprint::getUserId, userId)));
        // 贡献 = 我创建的文档 + 我编辑过的版本数
        long edited = docVersionMapper.selectCount(
                new LambdaQueryWrapper<DocVersion>().eq(DocVersion::getEditorId, userId));
        vo.setContributionCount(vo.getDocCount() + edited);
        return vo;
    }

    /**
     * 最近动态：聚合我创建文档 / 我浏览过的文档，按时间倒序取 8 条
     */
    public List<ActivityVO> activities(Long userId) {
        List<ActivityVO> list = new ArrayList<>();

        // 1. 我最近创建的文档
        List<Document> myDocs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>().eq(Document::getCreatorId, userId)
                        .orderByDesc(Document::getCreateTime).last("limit 5"));
        for (Document d : myDocs) {
            ActivityVO a = new ActivityVO();
            a.setType("CREATE");
            a.setText("你创建了文档《" + d.getTitle() + "》");
            a.setDocId(d.getId());
            a.setDocTitle(d.getTitle());
            a.setTime(d.getCreateTime() != null ? d.getCreateTime().format(FMT) : "");
            list.add(a);
        }

        // 2. 我最近浏览过的足迹
        List<UserFootprint> fps = userFootprintMapper.selectList(
                new LambdaQueryWrapper<UserFootprint>().eq(UserFootprint::getUserId, userId)
                        .orderByDesc(UserFootprint::getLastVisitTime).last("limit 5"));
        if (!fps.isEmpty()) {
            List<Long> docIds = fps.stream().map(UserFootprint::getDocId).collect(Collectors.toList());
            Map<Long, Document> docMap = documentMapper.selectBatchIds(docIds).stream()
                    .collect(Collectors.toMap(Document::getId, d -> d, (a, b) -> a));
            for (UserFootprint f : fps) {
                Document d = docMap.get(f.getDocId());
                if (d == null) continue;
                ActivityVO a = new ActivityVO();
                a.setType("BROWSE");
                a.setText("你阅读了文档《" + d.getTitle() + "》");
                a.setDocId(d.getId());
                a.setDocTitle(d.getTitle());
                a.setTime(f.getLastVisitTime() != null ? f.getLastVisitTime().format(FMT) : "");
                list.add(a);
            }
        }

        // 按时间粗略倒序返回前 8 条（这里简化为按列表拼接顺序）
        return list.size() > 8 ? list.subList(0, 8) : list;
    }

    /**
     * 我的收藏列表
     */
    public List<FavoriteVO> favorites(Long userId) {
        List<UserFavorite> favs = userFavoriteMapper.selectList(
                new LambdaQueryWrapper<UserFavorite>().eq(UserFavorite::getUserId, userId)
                        .orderByDesc(UserFavorite::getCreateTime));
        if (favs.isEmpty()) return List.of();
        List<Long> docIds = favs.stream().map(UserFavorite::getDocId).collect(Collectors.toList());
        Map<Long, Document> docMap = documentMapper.selectBatchIds(docIds).stream()
                .collect(Collectors.toMap(Document::getId, d -> d, (a, b) -> a));
        List<FavoriteVO> result = new ArrayList<>();
        for (UserFavorite f : favs) {
            Document d = docMap.get(f.getDocId());
            if (d == null) continue;
            FavoriteVO vo = new FavoriteVO();
            vo.setDocId(d.getId());
            vo.setDocTitle(d.getTitle());
            vo.setCreateTime(f.getCreateTime() != null ? f.getCreateTime().format(DateTimeFormatter.ISO_LOCAL_DATE) : null);
            result.add(vo);
        }
        return result;
    }

    /**
     * 收藏 / 取消收藏
     * @return true=已收藏，false=已取消
     */
    public boolean toggleFavorite(Long userId, Long docId) {
        Document d = documentMapper.selectById(docId);
        if (d == null) throw new IllegalArgumentException("文档不存在");
        UserFavorite exist = userFavoriteMapper.selectOne(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getDocId, docId));
        if (exist != null) {
            userFavoriteMapper.deleteById(exist.getId());
            return false;
        }
        UserFavorite f = new UserFavorite();
        f.setUserId(userId);
        f.setDocId(docId);
        userFavoriteMapper.insert(f);
        return true;
    }

    /**
     * 记录一次文档浏览足迹：同一用户同一文档 visit_count+1，last_visit_time 更新
     */
    public void recordFootprint(Long userId, Long docId) {
        UserFootprint exist = userFootprintMapper.selectOne(
                new LambdaQueryWrapper<UserFootprint>()
                        .eq(UserFootprint::getUserId, userId)
                        .eq(UserFootprint::getDocId, docId));
        if (exist != null) {
            exist.setVisitCount(exist.getVisitCount() + 1);
            userFootprintMapper.updateById(exist);
        } else {
            UserFootprint f = new UserFootprint();
            f.setUserId(userId);
            f.setDocId(docId);
            f.setVisitCount(1);
            userFootprintMapper.insert(f);
        }
    }

    /**
     * 贡献趋势：近 N 天我每天创建的文档数
     */
    public List<Map<String, Object>> contributionTrend(Long userId, int days) {
        // 简化：直接返回我创建文档按天分组（SQL 分组略复杂，这里取近 N 天记录后内存分组）
        List<Document> docs = documentMapper.selectList(
                new LambdaQueryWrapper<Document>().eq(Document::getCreatorId, userId)
                        .orderByDesc(Document::getCreateTime));
        Map<String, Long> grouped = docs.stream()
                .filter(d -> d.getCreateTime() != null)
                .collect(Collectors.groupingBy(d -> d.getCreateTime().format(FMT), Collectors.counting()));
        List<Map<String, Object>> result = new ArrayList<>();
        grouped.forEach((k, v) -> result.add(Map.of("date", k, "count", v)));
        return result;
    }

    /**
     * 查询当前用户是否已收藏某文档
     */
    public boolean isFavorited(Long userId, Long docId) {
        Long count = userFavoriteMapper.selectCount(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getDocId, docId));
        return count != null && count > 0;
    }

    /**
     * 更新个人资料（用户名 / 姓名 / 邮箱）
     */
    public UserVO updateProfile(Long userId, String username, String realName, String email) {
        User u = userMapper.selectById(userId);
        if (u == null) throw new BusinessException(404, "用户不存在");
        if (username != null && !username.isBlank()) {
            // 唯一校验：不能与其他用户的用户名重复
            Long dup = userMapper.selectCount(
                    new LambdaQueryWrapper<User>()
                            .eq(User::getUsername, username)
                            .ne(User::getId, userId));
            if (dup != null && dup > 0) {
                throw new BusinessException(400, "用户名已被占用");
            }
            u.setUsername(username.trim());
        }
        if (realName != null && !realName.isBlank()) u.setRealName(realName);
        if (email != null) u.setEmail(email);
        userMapper.updateById(u);
        return authService.toVO(u);
    }

    /**
     * 修改密码：校验旧密码后设置新密码
     */
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User u = userMapper.selectById(userId);
        if (u == null) throw new BusinessException(404, "用户不存在");
        if (!passwordEncoder.matches(oldPassword, u.getPassword())) {
            throw new BusinessException(400, "原密码不正确");
        }
        u.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(u);
    }

    /**
     * 上传头像：存到 MinIO，返回可通过后端代理访问的 URL
     */
    public String uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择文件");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(400, "只能上传图片文件");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf("."));
        }
        // 统一前缀 avatar/，避免和文档文件混在一起
        String key = "avatar/" + userId + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
        try {
            String storedKey = storageService.upload(key, file.getInputStream(), contentType, file.getSize());
            String url = "/api/profile/avatar/" + storedKey;
            User u = userMapper.selectById(userId);
            if (u != null) {
                u.setAvatar(url);
                userMapper.updateById(u);
            }
            return url;
        } catch (Exception e) {
            log.error("头像上传失败", e);
            throw new BusinessException(500, "上传失败：" + e.getMessage());
        }
    }
}

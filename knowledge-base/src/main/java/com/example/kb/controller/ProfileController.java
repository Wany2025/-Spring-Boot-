package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.dto.ActivityVO;
import com.example.kb.dto.FavoriteVO;
import com.example.kb.dto.ProfileStatsVO;
import com.example.kb.dto.UserVO;
import com.example.kb.security.SecurityUtils;
import com.example.kb.service.ProfileService;
import com.example.kb.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final StorageService storageService;

    /** 顶部 4 个统计数字 */
    @GetMapping("/stats")
    public Result<ProfileStatsVO> stats() {
        return Result.ok(profileService.stats(SecurityUtils.currentUserId()));
    }

    /** 最近动态 */
    @GetMapping("/activities")
    public Result<List<ActivityVO>> activities() {
        return Result.ok(profileService.activities(SecurityUtils.currentUserId()));
    }

    /** 我的收藏列表 */
    @GetMapping("/favorites")
    public Result<List<FavoriteVO>> favorites() {
        return Result.ok(profileService.favorites(SecurityUtils.currentUserId()));
    }

    /** 收藏 / 取消收藏某文档 */
    @PostMapping("/favorites/{docId}/toggle")
    public Result<Boolean> toggleFavorite(@PathVariable Long docId) {
        return Result.ok(profileService.toggleFavorite(SecurityUtils.currentUserId(), docId));
    }

    /** 贡献趋势（近 N 天） */
    @GetMapping("/contribution-trend")
    public Result<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(profileService.contributionTrend(SecurityUtils.currentUserId(), days));
    }

    /** 查询当前用户是否已收藏某文档 */
    @GetMapping("/favorites/{docId}/status")
    public Result<Boolean> favoriteStatus(@PathVariable Long docId) {
        return Result.ok(profileService.isFavorited(SecurityUtils.currentUserId(), docId));
    }

    /** 更新个人资料 */
    @PostMapping("/update")
    public Result<UserVO> updateProfile(@RequestBody Map<String, String> body) {
        return Result.ok(profileService.updateProfile(
                SecurityUtils.currentUserId(),
                body.get("username"),
                body.get("realName"),
                body.get("email")));
    }

    /** 修改密码 */
    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        profileService.changePassword(
                SecurityUtils.currentUserId(), body.get("oldPassword"), body.get("newPassword"));
        return Result.ok();
    }

    /** 上传头像，返回头像 URL */
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.ok(profileService.uploadAvatar(SecurityUtils.currentUserId(), file));
    }

    /** 头像下载代理：从 MinIO 读取图片直接返回，供前端 <img> 显示 */
    @GetMapping("/avatar/**")
    public ResponseEntity<InputStreamResource> downloadAvatar(HttpServletRequest request) {
        // 取出 /api/profile/avatar/ 后面的 key
        String uri = request.getRequestURI();
        String key = uri.substring(uri.indexOf("/avatar/") + "/avatar/".length());
        try {
            InputStream is = storageService.download(key);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE)
                    .body(new InputStreamResource(is));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}

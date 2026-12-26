package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.enums.RoleEnum;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.dto.LoginRequest;
import com.example.kb.dto.LoginVO;
import com.example.kb.dto.RegisterRequest;
import com.example.kb.dto.UserVO;
import com.example.kb.entity.Department;
import com.example.kb.entity.LoginLog;
import com.example.kb.entity.User;
import com.example.kb.mapper.DepartmentMapper;
import com.example.kb.mapper.LoginLogMapper;
import com.example.kb.mapper.UserMapper;
import com.example.kb.security.JwtUtil;
import com.example.kb.security.LoginUser;
import com.example.kb.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final DepartmentMapper departmentMapper;
    private final LoginLogMapper loginLogMapper;

    public LoginVO login(LoginRequest req) {
        LoginLog logEntry = new LoginLog();
        logEntry.setUsername(req.getUsername());
        logEntry.setCreateTime(LocalDateTime.now());
        try {
            HttpServletRequest request = currentRequest();
            if (request != null) {
                logEntry.setIp(resolveClientIp(request));
                logEntry.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
            }
        } catch (Exception ignore) { }

        try {
            User user = userMapper.selectOne(
                    new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
            if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
                logEntry.setStatus(0);
                logEntry.setMsg("用户名或密码错误");
                saveLog(logEntry);
                throw new BusinessException(401, "用户名或密码错误");
            }
            if (user.getStatus() == null || user.getStatus() != 1) {
                logEntry.setStatus(0);
                logEntry.setMsg("账号已被禁用");
                saveLog(logEntry);
                throw new BusinessException(403, "账号已被禁用");
            }
            String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getRole());
            logEntry.setStatus(1);
            logEntry.setMsg("登录成功");
            saveLog(logEntry);
            return new LoginVO(token, toVO(user));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            logEntry.setStatus(0);
            logEntry.setMsg("系统异常");
            saveLog(logEntry);
            throw e;
        }
    }

    private void saveLog(LoginLog entry) {
        try {
            loginLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("写入登录日志失败: {}", e.getMessage());
        }
    }

    private static HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) return ip.split(",")[0].trim();
        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isBlank()) return ip;
        return request.getRemoteAddr();
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static final String DEFAULT_AVATAR = "/images/default-avatar.png";

    public LoginVO register(RegisterRequest req) {
        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "用户名已存在");
        }
        User u = new User();
        u.setUsername(req.getUsername());
        u.setPassword(passwordEncoder.encode(req.getPassword()));
        u.setRealName(req.getRealName());
        u.setEmail(req.getEmail());
        u.setRole(RoleEnum.MEMBER.name());
        u.setStatus(1);
        // 新注册用户直接写入默认头像，避免后续读到 null 再前端兜底
        u.setAvatar(DEFAULT_AVATAR);
        userMapper.insert(u);
        String token = jwtUtil.generate(u.getId(), u.getUsername(), u.getRole());
        return new LoginVO(token, toVO(u));
    }

    public UserVO currentUser() {
        LoginUser loginUser = SecurityUtils.currentLoginUser();
        return toVO(loginUser.getUser());
    }

    public UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setEmail(user.getEmail());
        // 兜底：老用户或未设置头像的，统一回退到默认头像
        vo.setAvatar(user.getAvatar() == null || user.getAvatar().isBlank()
                ? DEFAULT_AVATAR : user.getAvatar());
        vo.setRole(user.getRole());
        // 部门信息
        vo.setDeptId(user.getDeptId());
        if (user.getDeptId() != null) {
            Department dept = departmentMapper.selectById(user.getDeptId());
            if (dept != null) vo.setDeptName(dept.getName());
        }
        return vo;
    }
}


package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.dto.UserVO;
import com.example.kb.entity.User;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final AuthService authService;

    public List<UserVO> searchByKeyword(String keyword, Long deptId) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(User::getUsername, keyword).or().like(User::getRealName, keyword));
        }
        if (deptId != null) {
            wrapper.eq(User::getDeptId, deptId);
        }
        wrapper.eq(User::getStatus, 1).last("limit 20");
        return userMapper.selectList(wrapper).stream().map(authService::toVO).toList();
    }

    public UserVO getById(Long id) {
        User u = userMapper.selectById(id);
        return u == null ? null : authService.toVO(u);
    }
}

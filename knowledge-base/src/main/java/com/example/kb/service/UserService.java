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

    public List<UserVO> searchByKeyword(String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(User::getUsername, keyword).or().like(User::getRealName, keyword);
        }
        wrapper.eq(User::getStatus, 1).last("limit 20");
        return userMapper.selectList(wrapper).stream().map(AuthService::toVO).toList();
    }

    public UserVO getById(Long id) {
        User u = userMapper.selectById(id);
        return u == null ? null : AuthService.toVO(u);
    }
}

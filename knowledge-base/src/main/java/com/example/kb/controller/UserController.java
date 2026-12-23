package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.dto.UserVO;
import com.example.kb.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public Result<List<UserVO>> search(@RequestParam(required = false) String keyword) {
        return Result.ok(userService.searchByKeyword(keyword));
    }
}

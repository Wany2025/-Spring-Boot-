package com.example.kb.controller;

import com.example.kb.common.Result;
import com.example.kb.dto.LoginRequest;
import com.example.kb.dto.LoginVO;
import com.example.kb.dto.RegisterRequest;
import com.example.kb.dto.UserVO;
import com.example.kb.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(authService.register(req));
    }

    @GetMapping("/me")
    public Result<UserVO> me() {

        return Result.ok(authService.currentUser());
    }
}

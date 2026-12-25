package com.example.kb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminUserVO {
    private Long id;
    private String username;
    private String realName;
    private String email;
    private String avatar;
    private String role;      // ADMIN / OWNER / MEMBER
    private Long deptId;
    private String deptName;
    private Integer status;   // 1 启用 0 禁用
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.example.kb.dto;

import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String realName;
    private String email;
    private String avatar;
    private String role;
    private Long deptId;
    private String deptName;
}

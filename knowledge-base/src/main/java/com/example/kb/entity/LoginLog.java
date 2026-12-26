package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_login_log")
public class LoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;
    private String ip;
    private String userAgent;
    /** 1=成功, 0=失败 */
    private Integer status;
    private String msg;
    private LocalDateTime createTime;
}

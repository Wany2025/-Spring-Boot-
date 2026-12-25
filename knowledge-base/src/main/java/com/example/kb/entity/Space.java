package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_space")
public class Space {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String description;
    private Integer visibility;
    private Long deptId;
    private Long ownerId;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

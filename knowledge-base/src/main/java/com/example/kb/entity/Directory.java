package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_directory")
public class Directory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long spaceId;
    private Long parentId;
    private String name;
    private Integer sortOrder;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

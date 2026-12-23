package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_space_member")
public class SpaceMember {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long spaceId;
    private Long userId;
    private LocalDateTime createTime;
}

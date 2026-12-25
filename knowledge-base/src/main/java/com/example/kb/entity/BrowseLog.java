package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kb_browse_log")
public class BrowseLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long docId;
    private Long userId;
    private LocalDateTime createTime;
}

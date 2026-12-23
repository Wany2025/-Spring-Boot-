package com.example.kb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kb_doc_tag")
public class DocTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long docId;
    private Long tagId;
}

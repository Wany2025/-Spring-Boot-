package com.example.kb.common;

import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {

    private List<T> list;    // 分页列表
    private long total;      // 总记录数
    private int page;        // 当前页码
    private int size;        // 每页记录数
    private long pages;      // 总页数

    public static <T> PageResult<T> of(List<T> all, int page, int size) {
        PageResult<T> r = new PageResult<>();
        r.setTotal(all.size());
        r.setPage(page);
        r.setSize(size);
        r.setPages((all.size() + size - 1) / size);
        int from = Math.max(0, (page - 1) * size);
        int to = Math.min(all.size(), from + size);
        r.setList(from >= all.size() ? List.of() : all.subList(from, to));
        return r;
    }
}

/*
*1.pages目前前端没有使用（冗余）
* */

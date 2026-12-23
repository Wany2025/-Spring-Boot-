package com.example.kb.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum VisibilityEnum {
    PRIVATE(1, "私有"),
    DEPT(2, "部门内"),
    PUBLIC(3, "公开");

    private final int code;
    private final String desc;

    public static VisibilityEnum of(int code) {
        for (VisibilityEnum v : values()) {
            if (v.code == code) return v;
        }
        return PRIVATE;
    }
}

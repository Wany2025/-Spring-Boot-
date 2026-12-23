package com.example.kb.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DocDetailVO extends DocVO {
    private String content;
}

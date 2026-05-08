package com.xueji.vo.note;

import lombok.Data;

@Data
public class NoteGraphNodeVO {
    private Long id;
    private String title;
    private Long categoryId;
    private Integer weight;
}

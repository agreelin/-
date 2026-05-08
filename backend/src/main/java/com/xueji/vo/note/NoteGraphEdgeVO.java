package com.xueji.vo.note;

import lombok.Data;

@Data
public class NoteGraphEdgeVO {
    private Long sourceId;
    private Long targetId;
    private String linkText;
}

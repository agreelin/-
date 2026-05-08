package com.xueji.vo.note;

import lombok.Data;

import java.util.List;

@Data
public class NoteGraphVO {
    private List<NoteGraphNodeVO> nodes;
    private List<NoteGraphEdgeVO> edges;
}

package com.xueji.vo.note;

import lombok.Data;

import java.util.List;

@Data
public class LinkedNotesVO {
    private List<NoteListVO> outgoing;
    private List<NoteListVO> incoming;
}

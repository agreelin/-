package com.xueji.service;

import com.xueji.dto.note.NoteLinkDTO;
import com.xueji.vo.note.LinkedNotesVO;
import com.xueji.vo.note.NoteGraphVO;
import com.xueji.vo.note.NoteListVO;

import java.util.List;

public interface NoteLinkService {

    NoteGraphVO getGraphData(Long userId);

    LinkedNotesVO getLinkedNotes(Long userId, Long noteId);

    List<NoteListVO> getBacklinks(Long userId, Long noteId);

    Long addLink(Long userId, NoteLinkDTO dto);

    void deleteLink(Long userId, Long linkId);

    void parseAndSyncLinks(Long noteId, Long userId, String content);
}

package com.xueji.service;

import com.xueji.common.PageResult;
import com.xueji.dto.note.NoteAddDTO;
import com.xueji.dto.note.NoteQueryDTO;
import com.xueji.dto.note.NoteUpdateDTO;
import com.xueji.vo.note.NoteListVO;
import com.xueji.vo.note.NoteVersionListVO;
import com.xueji.vo.note.NoteVersionVO;
import com.xueji.vo.note.NoteVO;

import java.util.List;

public interface NoteService {

    Long addNote(Long userId, NoteAddDTO dto);

    void updateNote(Long userId, Long noteId, NoteUpdateDTO dto);

    void deleteNote(Long userId, Long noteId);

    void restoreNote(Long userId, Long noteId);

    void forceDeleteNote(Long userId, Long noteId);

    void clearTrash(Long userId);

    PageResult<NoteListVO> trashList(Long userId, String keyword, Integer pageNum, Integer pageSize);

    List<NoteVersionListVO> listVersions(Long userId, Long noteId);

    NoteVersionVO getVersion(Long userId, Long noteId, Long versionId);

    void restoreVersion(Long userId, Long noteId, Long versionId);

    void deleteVersion(Long userId, Long noteId, Long versionId);

    NoteVO getDetail(Long userId, Long noteId);

    PageResult<NoteListVO> pageList(Long userId, NoteQueryDTO dto);

    PageResult<NoteListVO> search(Long userId, String keyword, Integer pageNum, Integer pageSize);

    List<NoteListVO> recent(Long userId);

    List<NoteListVO> starred(Long userId);

    void toggleStar(Long userId, Long noteId);

    void toggleTop(Long userId, Long noteId);

    List<NoteListVO> unlinked(Long userId);
}

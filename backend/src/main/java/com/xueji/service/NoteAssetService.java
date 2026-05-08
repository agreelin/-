package com.xueji.service;

import com.xueji.vo.note.NoteAssetVO;
import org.springframework.web.multipart.MultipartFile;

public interface NoteAssetService {

    NoteAssetVO uploadAsset(Long userId, Long noteId, MultipartFile file);
}


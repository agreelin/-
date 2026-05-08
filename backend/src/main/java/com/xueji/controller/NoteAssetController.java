package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.service.NoteAssetService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.note.NoteAssetVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/notes/assets")
@RequiredArgsConstructor
public class NoteAssetController {

    private final NoteAssetService noteAssetService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<NoteAssetVO> upload(@RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "noteId", required = false) Long noteId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteAssetService.uploadAsset(userId, noteId, file));
    }
}


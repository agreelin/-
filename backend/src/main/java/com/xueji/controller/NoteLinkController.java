package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.note.NoteLinkDTO;
import com.xueji.service.NoteLinkService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.note.LinkedNotesVO;
import com.xueji.vo.note.NoteGraphVO;
import com.xueji.vo.note.NoteListVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteLinkController {

    private final NoteLinkService noteLinkService;

    @GetMapping("/graph")
    public Result<NoteGraphVO> graph() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteLinkService.getGraphData(userId));
    }

    @GetMapping("/{id}/links")
    public Result<LinkedNotesVO> linkedNotes(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteLinkService.getLinkedNotes(userId, id));
    }

    @PostMapping("/links")
    public Result<Long> addLink(@RequestBody @Valid NoteLinkDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteLinkService.addLink(userId, dto));
    }

    @DeleteMapping("/links/{linkId}")
    public Result<Void> deleteLink(@PathVariable("linkId") Long linkId) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteLinkService.deleteLink(userId, linkId);
        return Result.success();
    }

    @GetMapping("/{id}/backlinks")
    public Result<List<NoteListVO>> backlinks(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteLinkService.getBacklinks(userId, id));
    }
}

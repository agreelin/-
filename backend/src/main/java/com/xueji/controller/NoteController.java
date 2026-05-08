package com.xueji.controller;

import com.xueji.common.PageResult;
import com.xueji.common.Result;
import com.xueji.dto.note.NoteAddDTO;
import com.xueji.dto.note.NoteQueryDTO;
import com.xueji.dto.note.NoteUpdateDTO;
import com.xueji.service.NoteService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.note.NoteListVO;
import com.xueji.vo.note.NoteVersionListVO;
import com.xueji.vo.note.NoteVersionVO;
import com.xueji.vo.note.NoteVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    @PostMapping
    public Result<Long> add(@RequestBody @Valid NoteAddDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.addNote(userId, dto));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody @Valid NoteUpdateDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.updateNote(userId, id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.deleteNote(userId, id);
        return Result.success();
    }

    @GetMapping("/trash")
    public Result<PageResult<NoteListVO>> trash(@RequestParam(value = "keyword", required = false) String keyword,
                                                @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.trashList(userId, keyword, pageNum, pageSize));
    }

    @PutMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.restoreNote(userId, id);
        return Result.success();
    }

    @DeleteMapping("/{id}/force")
    public Result<Void> forceDelete(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.forceDeleteNote(userId, id);
        return Result.success();
    }

    @DeleteMapping("/trash")
    public Result<Void> clearTrash() {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.clearTrash(userId);
        return Result.success();
    }

    @GetMapping("/{id}/versions")
    public Result<List<NoteVersionListVO>> versions(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.listVersions(userId, id));
    }

    @GetMapping("/{id}/versions/{versionId}")
    public Result<NoteVersionVO> versionDetail(@PathVariable("id") Long id, @PathVariable("versionId") Long versionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.getVersion(userId, id, versionId));
    }

    @PostMapping("/{id}/versions/{versionId}/restore")
    public Result<Void> restoreVersion(@PathVariable("id") Long id, @PathVariable("versionId") Long versionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.restoreVersion(userId, id, versionId);
        return Result.success();
    }

    @DeleteMapping("/{id}/versions/{versionId}")
    public Result<Void> deleteVersion(@PathVariable("id") Long id, @PathVariable("versionId") Long versionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.deleteVersion(userId, id, versionId);
        return Result.success();
    }

    @PostMapping("/{id}/versions/{versionId}/delete")
    public Result<Void> deleteVersionByPost(@PathVariable("id") Long id, @PathVariable("versionId") Long versionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.deleteVersion(userId, id, versionId);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<NoteVO> detail(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.getDetail(userId, id));
    }

    @GetMapping
    public Result<PageResult<NoteListVO>> page(NoteQueryDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.pageList(userId, dto));
    }

    @GetMapping("/search")
    public Result<PageResult<NoteListVO>> search(@RequestParam("keyword") String keyword,
                                                  @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                  @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.search(userId, keyword, pageNum, pageSize));
    }

    @GetMapping("/recent")
    public Result<List<NoteListVO>> recent() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.recent(userId));
    }

    @GetMapping("/starred")
    public Result<List<NoteListVO>> starred() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.starred(userId));
    }

    @PutMapping("/{id}/star")
    public Result<Void> toggleStar(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.toggleStar(userId, id);
        return Result.success();
    }

    @PutMapping("/{id}/top")
    public Result<Void> toggleTop(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        noteService.toggleTop(userId, id);
        return Result.success();
    }

    @GetMapping("/unlinked")
    public Result<List<NoteListVO>> unlinked() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(noteService.unlinked(userId));
    }
}

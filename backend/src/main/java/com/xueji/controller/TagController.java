package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.tag.TagAddDTO;
import com.xueji.dto.tag.TagUpdateDTO;
import com.xueji.service.TagService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.tag.TagVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @PostMapping
    public Result<Long> add(@RequestBody @Valid TagAddDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(tagService.addTag(userId, dto));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody @Valid TagUpdateDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        tagService.updateTag(userId, id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        tagService.deleteTag(userId, id);
        return Result.success();
    }

    @GetMapping
    public Result<List<TagVO>> list() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(tagService.listTags(userId));
    }

    @GetMapping("/cloud")
    public Result<List<TagVO>> cloud() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(tagService.tagCloud(userId));
    }
}

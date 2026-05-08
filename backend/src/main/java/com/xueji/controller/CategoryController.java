package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.category.CategoryAddDTO;
import com.xueji.dto.category.CategorySortDTO;
import com.xueji.dto.category.CategoryUpdateDTO;
import com.xueji.service.CategoryService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.category.CategoryTreeVO;
import com.xueji.vo.category.CategoryVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @PostMapping
    public Result<Long> add(@RequestBody @Valid CategoryAddDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(categoryService.addCategory(userId, dto));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody @Valid CategoryUpdateDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        categoryService.updateCategory(userId, id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id,
                               @RequestParam(value = "force", defaultValue = "false") boolean force) {
        Long userId = SecurityUtils.getCurrentUserId();
        categoryService.deleteCategory(userId, id, force);
        return Result.success();
    }

    @GetMapping("/tree")
    public Result<List<CategoryTreeVO>> tree() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(categoryService.getCategoryTree(userId));
    }

    @GetMapping
    public Result<List<CategoryVO>> list() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(categoryService.listCategories(userId));
    }

    @PutMapping("/sort")
    public Result<Void> sort(@RequestBody @Valid List<CategorySortDTO> sortList) {
        Long userId = SecurityUtils.getCurrentUserId();
        categoryService.sortCategories(userId, sortList);
        return Result.success();
    }
}

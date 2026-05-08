package com.xueji.service;

import com.xueji.dto.category.CategoryAddDTO;
import com.xueji.dto.category.CategorySortDTO;
import com.xueji.dto.category.CategoryUpdateDTO;
import com.xueji.vo.category.CategoryTreeVO;
import com.xueji.vo.category.CategoryVO;

import java.util.List;

public interface CategoryService {

    Long addCategory(Long userId, CategoryAddDTO dto);

    void updateCategory(Long userId, Long categoryId, CategoryUpdateDTO dto);

    void deleteCategory(Long userId, Long categoryId, boolean forceDelete);

    List<CategoryTreeVO> getCategoryTree(Long userId);

    List<CategoryVO> listCategories(Long userId);

    void sortCategories(Long userId, List<CategorySortDTO> sortList);
}

package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xueji.dto.category.CategoryAddDTO;
import com.xueji.dto.category.CategorySortDTO;
import com.xueji.dto.category.CategoryUpdateDTO;
import com.xueji.entity.NoteCategory;
import com.xueji.entity.NoteInfo;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.NoteCategoryMapper;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.service.CategoryService;
import com.xueji.service.OperationLogService;
import com.xueji.vo.category.CategoryTreeVO;
import com.xueji.vo.category.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final NoteCategoryMapper noteCategoryMapper;
    private final NoteInfoMapper noteInfoMapper;
    private final OperationLogService operationLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addCategory(Long userId, CategoryAddDTO dto) {
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (parentId > 0) {
            ensureCategoryOwnership(userId, parentId);
        }

        NoteCategory category = new NoteCategory();
        category.setUserId(userId);
        category.setParentId(parentId);
        category.setName(dto.getName());
        category.setIcon(dto.getIcon());
        category.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        noteCategoryMapper.insert(category);
        operationLogService.saveLog(userId, "CATEGORY", "ADD", "新增分类: " + dto.getName());
        return category.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long userId, Long categoryId, CategoryUpdateDTO dto) {
        NoteCategory category = ensureCategoryOwnership(userId, categoryId);
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (parentId > 0) {
            if (Objects.equals(parentId, categoryId)) {
                throw new BusinessException(400, "父分类不能是自己");
            }
            ensureCategoryOwnership(userId, parentId);
        }

        category.setParentId(parentId);
        category.setName(dto.getName());
        category.setIcon(dto.getIcon());
        category.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        noteCategoryMapper.updateById(category);
        operationLogService.saveLog(userId, "CATEGORY", "UPDATE", "更新分类: " + dto.getName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long userId, Long categoryId, boolean forceDelete) {
        ensureCategoryOwnership(userId, categoryId);
        List<NoteCategory> all = listUserCategories(userId);
        Map<Long, List<Long>> childMap = buildChildIdMap(all);

        List<Long> targetIds = new ArrayList<>();
        targetIds.add(categoryId);
        collectDescendants(categoryId, childMap, targetIds);

        if (targetIds.size() > 1 && !forceDelete) {
            throw new BusinessException(400, "存在子分类，请使用 force=true 后重试");
        }

        noteInfoMapper.update(
                null,
                new LambdaUpdateWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .in(NoteInfo::getCategoryId, targetIds)
                        .set(NoteInfo::getCategoryId, 0L)
        );

        for (Long id : targetIds) {
            noteCategoryMapper.deleteById(id);
        }
        operationLogService.saveLog(userId, "CATEGORY", "DELETE", "删除分类ID: " + categoryId);
    }

    @Override
    public List<CategoryTreeVO> getCategoryTree(Long userId) {
        List<NoteCategory> categories = listUserCategories(userId);
        Map<Long, Integer> countMap = countNoteByCategory(userId);

        Map<Long, CategoryTreeVO> voMap = new HashMap<>();
        for (NoteCategory category : categories) {
            CategoryTreeVO vo = new CategoryTreeVO();
            BeanUtils.copyProperties(category, vo);
            vo.setNoteCount(countMap.getOrDefault(category.getId(), 0));
            voMap.put(category.getId(), vo);
        }

        List<CategoryTreeVO> roots = new ArrayList<>();
        for (NoteCategory category : categories) {
            CategoryTreeVO current = voMap.get(category.getId());
            if (category.getParentId() == null || category.getParentId() == 0) {
                roots.add(current);
                continue;
            }
            CategoryTreeVO parent = voMap.get(category.getParentId());
            if (parent == null) {
                roots.add(current);
                continue;
            }
            parent.getChildren().add(current);
        }

        sortTree(roots);
        return roots;
    }

    @Override
    public List<CategoryVO> listCategories(Long userId) {
        List<NoteCategory> categories = listUserCategories(userId);
        Map<Long, Integer> countMap = countNoteByCategory(userId);

        List<CategoryVO> results = new ArrayList<>();
        for (NoteCategory category : categories) {
            CategoryVO vo = new CategoryVO();
            BeanUtils.copyProperties(category, vo);
            vo.setNoteCount(countMap.getOrDefault(category.getId(), 0));
            results.add(vo);
        }
        results.sort((left, right) -> {
            int sortCompare = Integer.compare(
                    left.getSortOrder() == null ? 0 : left.getSortOrder(),
                    right.getSortOrder() == null ? 0 : right.getSortOrder()
            );
            if (sortCompare != 0) {
                return sortCompare;
            }
            return Long.compare(left.getId(), right.getId());
        });
        return results;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sortCategories(Long userId, List<CategorySortDTO> sortList) {
        if (sortList == null || sortList.isEmpty()) {
            return;
        }
        Set<Long> processed = new HashSet<>();
        for (CategorySortDTO item : sortList) {
            if (!processed.add(item.getId())) {
                continue;
            }
            NoteCategory category = ensureCategoryOwnership(userId, item.getId());
            category.setSortOrder(item.getSortOrder());
            noteCategoryMapper.updateById(category);
        }
    }

    private NoteCategory ensureCategoryOwnership(Long userId, Long categoryId) {
        NoteCategory category = noteCategoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        if (!Objects.equals(category.getUserId(), userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        return category;
    }

    private List<NoteCategory> listUserCategories(Long userId) {
        return noteCategoryMapper.selectList(
                new LambdaQueryWrapper<NoteCategory>()
                        .eq(NoteCategory::getUserId, userId)
        );
    }

    private Map<Long, List<Long>> buildChildIdMap(List<NoteCategory> categories) {
        Map<Long, List<Long>> childMap = new HashMap<>();
        for (NoteCategory category : categories) {
            Long parentId = category.getParentId() == null ? 0L : category.getParentId();
            childMap.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category.getId());
        }
        return childMap;
    }

    private void collectDescendants(Long id, Map<Long, List<Long>> childMap, List<Long> targetIds) {
        List<Long> children = childMap.get(id);
        if (children == null || children.isEmpty()) {
            return;
        }
        for (Long childId : children) {
            targetIds.add(childId);
            collectDescendants(childId, childMap, targetIds);
        }
    }

    private Map<Long, Integer> countNoteByCategory(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .select(NoteInfo::getCategoryId)
        );
        Map<Long, Integer> countMap = new HashMap<>();
        for (NoteInfo note : notes) {
            Long categoryId = note.getCategoryId();
            if (categoryId == null || categoryId == 0) {
                continue;
            }
            countMap.put(categoryId, countMap.getOrDefault(categoryId, 0) + 1);
        }
        return countMap;
    }

    private void sortTree(List<CategoryTreeVO> nodes) {
        nodes.sort((left, right) -> {
            int sortCompare = Integer.compare(
                    left.getSortOrder() == null ? 0 : left.getSortOrder(),
                    right.getSortOrder() == null ? 0 : right.getSortOrder()
            );
            if (sortCompare != 0) {
                return sortCompare;
            }
            return Long.compare(left.getId(), right.getId());
        });
        for (CategoryTreeVO node : nodes) {
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                sortTree(node.getChildren());
            }
        }
    }
}

package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.dto.tag.TagAddDTO;
import com.xueji.dto.tag.TagUpdateDTO;
import com.xueji.entity.NoteTag;
import com.xueji.entity.NoteTagRelation;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.NoteTagMapper;
import com.xueji.mapper.NoteTagRelationMapper;
import com.xueji.service.TagService;
import com.xueji.vo.tag.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

    private final NoteTagMapper noteTagMapper;
    private final NoteTagRelationMapper noteTagRelationMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addTag(Long userId, TagAddDTO dto) {
        ensureTagNameUnique(userId, dto.getName(), null);
        NoteTag noteTag = new NoteTag();
        noteTag.setUserId(userId);
        noteTag.setName(dto.getName());
        noteTag.setColor(dto.getColor() == null || dto.getColor().isBlank() ? "#409EFF" : dto.getColor());
        noteTagMapper.insert(noteTag);
        return noteTag.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTag(Long userId, Long tagId, TagUpdateDTO dto) {
        NoteTag noteTag = ensureTagOwnership(userId, tagId);
        ensureTagNameUnique(userId, dto.getName(), tagId);
        noteTag.setName(dto.getName());
        noteTag.setColor(dto.getColor() == null || dto.getColor().isBlank() ? "#409EFF" : dto.getColor());
        noteTagMapper.updateById(noteTag);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTag(Long userId, Long tagId) {
        ensureTagOwnership(userId, tagId);
        noteTagMapper.deleteById(tagId);
        noteTagRelationMapper.delete(new LambdaQueryWrapper<NoteTagRelation>().eq(NoteTagRelation::getTagId, tagId));
    }

    @Override
    public List<TagVO> listTags(Long userId) {
        List<NoteTag> tags = noteTagMapper.selectList(
                new LambdaQueryWrapper<NoteTag>()
                        .eq(NoteTag::getUserId, userId)
                        .orderByAsc(NoteTag::getName)
        );
        return buildTagVOList(tags);
    }

    @Override
    public List<TagVO> tagCloud(Long userId) {
        List<NoteTag> tags = noteTagMapper.selectList(new LambdaQueryWrapper<NoteTag>().eq(NoteTag::getUserId, userId));
        List<TagVO> list = buildTagVOList(tags);
        list.sort((left, right) -> {
            int countCompare = Integer.compare(right.getNoteCount(), left.getNoteCount());
            if (countCompare != 0) {
                return countCompare;
            }
            return left.getName().compareToIgnoreCase(right.getName());
        });
        return list;
    }

    private List<TagVO> buildTagVOList(List<NoteTag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        List<Long> tagIds = tags.stream().map(NoteTag::getId).toList();
        Map<Long, Integer> countMap = countNoteByTag(tagIds);

        List<TagVO> results = new ArrayList<>();
        for (NoteTag tag : tags) {
            TagVO tagVO = new TagVO();
            tagVO.setId(tag.getId());
            tagVO.setName(tag.getName());
            tagVO.setColor(tag.getColor());
            tagVO.setNoteCount(countMap.getOrDefault(tag.getId(), 0));
            results.add(tagVO);
        }
        return results;
    }

    private Map<Long, Integer> countNoteByTag(List<Long> tagIds) {
        List<NoteTagRelation> relations = noteTagRelationMapper.selectList(
                new LambdaQueryWrapper<NoteTagRelation>().in(NoteTagRelation::getTagId, tagIds)
        );
        Map<Long, Integer> countMap = new HashMap<>();
        for (NoteTagRelation relation : relations) {
            Long tagId = relation.getTagId();
            countMap.put(tagId, countMap.getOrDefault(tagId, 0) + 1);
        }
        return countMap;
    }

    private NoteTag ensureTagOwnership(Long userId, Long tagId) {
        NoteTag tag = noteTagMapper.selectById(tagId);
        if (tag == null) {
            throw new BusinessException(404, "标签不存在");
        }
        if (!Objects.equals(tag.getUserId(), userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        return tag;
    }

    private void ensureTagNameUnique(Long userId, String name, Long ignoreId) {
        NoteTag existing = noteTagMapper.selectOne(
                new LambdaQueryWrapper<NoteTag>()
                        .eq(NoteTag::getUserId, userId)
                        .eq(NoteTag::getName, name)
                        .last("limit 1")
        );
        if (existing == null) {
            return;
        }
        if (ignoreId != null && Objects.equals(existing.getId(), ignoreId)) {
            return;
        }
        throw new BusinessException(400, "标签名已存在");
    }
}

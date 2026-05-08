package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xueji.common.PageResult;
import com.xueji.dto.note.NoteAddDTO;
import com.xueji.dto.note.NoteQueryDTO;
import com.xueji.dto.note.NoteUpdateDTO;
import com.xueji.entity.NoteCategory;
import com.xueji.entity.NoteInfo;
import com.xueji.entity.NoteLink;
import com.xueji.entity.NoteTag;
import com.xueji.entity.NoteTagRelation;
import com.xueji.entity.NoteVersion;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.NoteCategoryMapper;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.mapper.NoteLinkMapper;
import com.xueji.mapper.NoteTagMapper;
import com.xueji.mapper.NoteTagRelationMapper;
import com.xueji.mapper.NoteVersionMapper;
import com.xueji.service.NoteLinkService;
import com.xueji.service.NoteService;
import com.xueji.service.NoteContentRepositoryService;
import com.xueji.service.OperationLogService;
import com.xueji.utils.MarkdownUtils;
import com.xueji.vo.note.NoteListVO;
import com.xueji.vo.note.NoteVersionListVO;
import com.xueji.vo.note.NoteVersionVO;
import com.xueji.vo.note.NoteVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoteServiceImpl implements NoteService {

    private final NoteInfoMapper noteInfoMapper;
    private final NoteTagRelationMapper noteTagRelationMapper;
    private final NoteLinkMapper noteLinkMapper;
    private final NoteTagMapper noteTagMapper;
    private final NoteCategoryMapper noteCategoryMapper;
    private final NoteVersionMapper noteVersionMapper;
    private final OperationLogService operationLogService;
    private final NoteLinkService noteLinkService;
    private final NoteContentRepositoryService noteContentRepositoryService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addNote(Long userId, NoteAddDTO dto) {
        NoteInfo note = new NoteInfo();
        LocalDateTime now = LocalDateTime.now();
        note.setUserId(userId);
        note.setCategoryId(dto.getCategoryId() == null ? 0L : dto.getCategoryId());
        note.setTitle(dto.getTitle());
        note.setContent("");
        note.setCover(dto.getCover());
        note.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        note.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        note.setIsStarred(dto.getIsStarred() == null ? 0 : dto.getIsStarred());
        note.setViewCount(0);
        note.setWordCount(MarkdownUtils.countWords(dto.getContent()));
        note.setSummary(MarkdownUtils.generateSummary(dto.getContent(), 150));
        note.setCreateTime(now);
        note.setUpdateTime(now);
        noteInfoMapper.insert(note);

        String pointer = noteContentRepositoryService.saveContent(userId, note.getId(), dto.getContent());
        note.setContent(pointer);
        noteInfoMapper.updateById(note);

        syncTagRelations(note.getId(), dto.getTagIds());
        noteLinkService.parseAndSyncLinks(note.getId(), userId, dto.getContent());
        operationLogService.saveLog(userId, "NOTE", "ADD", "新建笔记: " + dto.getTitle());
        return note.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNote(Long userId, Long noteId, NoteUpdateDTO dto) {
        NoteInfo note = getOwnedNote(userId, noteId);
        createVersionSnapshot(note, "UPDATE");
        note.setCategoryId(dto.getCategoryId() == null ? 0L : dto.getCategoryId());
        note.setTitle(dto.getTitle());
        note.setContent(noteContentRepositoryService.saveContent(userId, noteId, dto.getContent()));
        note.setCover(dto.getCover());
        note.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        note.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        note.setIsStarred(dto.getIsStarred() == null ? 0 : dto.getIsStarred());
        note.setWordCount(MarkdownUtils.countWords(dto.getContent()));
        note.setSummary(MarkdownUtils.generateSummary(dto.getContent(), 150));
        note.setUpdateTime(LocalDateTime.now());
        noteInfoMapper.updateById(note);

        syncTagRelations(noteId, dto.getTagIds());
        noteLinkService.parseAndSyncLinks(noteId, userId, dto.getContent());
        operationLogService.saveLog(userId, "NOTE", "UPDATE", "更新笔记: " + dto.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNote(Long userId, Long noteId) {
        NoteInfo note = getOwnedNote(userId, noteId);
        int updated = noteInfoMapper.moveToTrash(userId, noteId);
        if (updated <= 0) {
            throw new BusinessException(400, "移动到回收站失败");
        }
        operationLogService.saveLog(userId, "NOTE", "TRASH", "移入回收站: " + note.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreNote(Long userId, Long noteId) {
        NoteInfo note = getOwnedDeletedNote(userId, noteId);
        int updated = noteInfoMapper.restoreFromTrash(userId, noteId);
        if (updated <= 0) {
            throw new BusinessException(400, "恢复笔记失败");
        }
        operationLogService.saveLog(userId, "NOTE", "RESTORE", "恢复笔记: " + note.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void forceDeleteNote(Long userId, Long noteId) {
        NoteInfo note = getOwnedDeletedNote(userId, noteId);
        hardDeleteNote(note);
        operationLogService.saveLog(userId, "NOTE", "FORCE_DELETE", "彻底删除笔记ID: " + noteId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearTrash(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectAllDeleted(userId);
        for (NoteInfo note : notes) {
            hardDeleteNote(note);
        }
        operationLogService.saveLog(userId, "NOTE", "CLEAR_TRASH", "清空回收站: " + notes.size() + "篇");
    }

    @Override
    public PageResult<NoteListVO> trashList(Long userId, String keyword, Integer pageNum, Integer pageSize) {
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        String safeKeyword = keyword == null ? "" : keyword.trim();
        Long total = noteInfoMapper.countTrash(userId, safeKeyword);
        List<NoteInfo> records = noteInfoMapper.selectTrashPage(userId, safeKeyword, offset, safePageSize);

        PageResult<NoteListVO> pageResult = new PageResult<>();
        pageResult.setCurrent((long) safePageNum);
        pageResult.setTotal(total);
        pageResult.setPages((long) Math.ceil(total * 1.0 / safePageSize));
        pageResult.setRecords(records.stream().map(this::toListVO).toList());
        return pageResult;
    }

    @Override
    public List<NoteVersionListVO> listVersions(Long userId, Long noteId) {
        getOwnedNote(userId, noteId);
        return noteVersionMapper.selectList(
                new LambdaQueryWrapper<NoteVersion>()
                        .eq(NoteVersion::getUserId, userId)
                        .eq(NoteVersion::getNoteId, noteId)
                        .orderByDesc(NoteVersion::getVersionNo)
        ).stream().map(this::toVersionListVO).toList();
    }

    @Override
    public NoteVersionVO getVersion(Long userId, Long noteId, Long versionId) {
        getOwnedNote(userId, noteId);
        NoteVersion version = getOwnedVersion(userId, noteId, versionId);
        NoteVersionVO vo = new NoteVersionVO();
        BeanUtils.copyProperties(version, vo);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreVersion(Long userId, Long noteId, Long versionId) {
        NoteInfo note = getOwnedNote(userId, noteId);
        NoteVersion version = getOwnedVersion(userId, noteId, versionId);
        createVersionSnapshot(note, "RESTORE_BACKUP");

        String pointer = noteContentRepositoryService.saveContent(userId, noteId, version.getContent());
        note.setTitle(version.getTitle());
        note.setContent(pointer);
        note.setCategoryId(version.getCategoryId() == null ? 0L : version.getCategoryId());
        note.setCover(version.getCover());
        note.setStatus(version.getStatus() == null ? 1 : version.getStatus());
        note.setIsTop(version.getIsTop() == null ? 0 : version.getIsTop());
        note.setIsStarred(version.getIsStarred() == null ? 0 : version.getIsStarred());
        note.setWordCount(MarkdownUtils.countWords(version.getContent()));
        note.setSummary(MarkdownUtils.generateSummary(version.getContent(), 150));
        if (noteInfoMapper.updateRestoredVersion(note) <= 0) {
            throw new BusinessException(400, "恢复历史版本失败");
        }
        noteLinkService.parseAndSyncLinks(noteId, userId, version.getContent());
        operationLogService.saveLog(userId, "NOTE", "RESTORE_VERSION", "恢复历史版本: " + note.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteVersion(Long userId, Long noteId, Long versionId) {
        getOwnedNote(userId, noteId);
        NoteVersion version = getOwnedVersion(userId, noteId, versionId);
        noteVersionMapper.deleteById(version.getId());
        operationLogService.saveLog(userId, "NOTE", "DELETE_VERSION", "删除历史版本: " + noteId + "#v" + version.getVersionNo());
    }

    @Override
    public NoteVO getDetail(Long userId, Long noteId) {
        NoteInfo note = getOwnedNote(userId, noteId);
        NoteVO noteVO = new NoteVO();
        BeanUtils.copyProperties(note, noteVO);
        noteVO.setContent(noteContentRepositoryService.readContent(note.getContent()));

        if (note.getCategoryId() != null && note.getCategoryId() > 0) {
            NoteCategory category = noteCategoryMapper.selectById(note.getCategoryId());
            if (category != null && Objects.equals(category.getUserId(), userId)) {
                noteVO.setCategoryName(category.getName());
            }
        }

        List<NoteTagRelation> relations = noteTagRelationMapper.selectList(
                new LambdaQueryWrapper<NoteTagRelation>().eq(NoteTagRelation::getNoteId, noteId)
        );
        List<Long> tagIds = relations.stream().map(NoteTagRelation::getTagId).distinct().toList();
        noteVO.setTagIds(tagIds);

        if (!tagIds.isEmpty()) {
            List<NoteTag> tags = noteTagMapper.selectList(
                    new LambdaQueryWrapper<NoteTag>()
                            .eq(NoteTag::getUserId, userId)
                            .in(NoteTag::getId, tagIds)
            );
            noteVO.setTagNames(tags.stream().map(NoteTag::getName).toList());
        } else {
            noteVO.setTagNames(new ArrayList<>());
        }

        Long backlinks = noteLinkMapper.selectCount(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, userId)
                        .eq(NoteLink::getTargetNoteId, noteId)
        );
        noteVO.setBacklinkCount(backlinks.intValue());
        return noteVO;
    }

    @Override
    public PageResult<NoteListVO> pageList(Long userId, NoteQueryDTO dto) {
        Page<NoteInfo> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<NoteInfo> queryWrapper = new LambdaQueryWrapper<NoteInfo>()
                .eq(NoteInfo::getUserId, userId)
                .like(dto.getKeyword() != null && !dto.getKeyword().isBlank(), NoteInfo::getTitle, dto.getKeyword())
                .eq(dto.getCategoryId() != null, NoteInfo::getCategoryId, dto.getCategoryId())
                .eq(dto.getStatus() != null, NoteInfo::getStatus, dto.getStatus())
                .eq(dto.getIsStarred() != null, NoteInfo::getIsStarred, dto.getIsStarred());

        applySort(queryWrapper, dto.getSortBy());

        if (dto.getTagId() != null) {
            List<NoteTagRelation> relations = noteTagRelationMapper.selectList(
                    new LambdaQueryWrapper<NoteTagRelation>().eq(NoteTagRelation::getTagId, dto.getTagId())
            );
            List<Long> noteIds = relations.stream().map(NoteTagRelation::getNoteId).toList();
            if (noteIds.isEmpty()) {
                return emptyPageResult(dto.getPageNum());
            }
            queryWrapper.in(NoteInfo::getId, noteIds);
        }

        Page<NoteInfo> resultPage = noteInfoMapper.selectPage(page, queryWrapper);
        return convertPage(resultPage);
    }

    @Override
    public PageResult<NoteListVO> search(Long userId, String keyword, Integer pageNum, Integer pageSize) {
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        List<NoteInfo> allNotes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .orderByDesc(NoteInfo::getUpdateTime)
        );
        List<NoteInfo> filtered = allNotes.stream().filter(note -> {
            if (kw.isBlank()) {
                return true;
            }
            String title = note.getTitle() == null ? "" : note.getTitle().toLowerCase();
            if (title.contains(kw)) {
                return true;
            }
            String content = noteContentRepositoryService.readContent(note.getContent()).toLowerCase();
            return content.contains(kw);
        }).toList();

        int total = filtered.size();
        int offset = (safePageNum - 1) * safePageSize;
        List<NoteInfo> records = offset >= total
                ? List.of()
                : filtered.subList(offset, Math.min(offset + safePageSize, total));

        PageResult<NoteListVO> pageResult = new PageResult<>();
        pageResult.setCurrent((long) safePageNum);
        pageResult.setTotal((long) total);
        pageResult.setPages((long) Math.ceil(total * 1.0 / safePageSize));
        pageResult.setRecords(records.stream().map(this::toListVO).toList());
        return pageResult;
    }

    @Override
    public List<NoteListVO> recent(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .orderByDesc(NoteInfo::getUpdateTime)
                        .last("limit 10")
        );
        return notes.stream().map(this::toListVO).toList();
    }

    @Override
    public List<NoteListVO> starred(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .eq(NoteInfo::getIsStarred, 1)
                        .orderByDesc(NoteInfo::getUpdateTime)
        );
        return notes.stream().map(this::toListVO).toList();
    }

    @Override
    public void toggleStar(Long userId, Long noteId) {
        NoteInfo note = getOwnedNote(userId, noteId);
        note.setIsStarred(note.getIsStarred() != null && note.getIsStarred() == 1 ? 0 : 1);
        noteInfoMapper.updateById(note);
    }

    @Override
    public void toggleTop(Long userId, Long noteId) {
        NoteInfo note = getOwnedNote(userId, noteId);
        note.setIsTop(note.getIsTop() != null && note.getIsTop() == 1 ? 0 : 1);
        noteInfoMapper.updateById(note);
    }

    @Override
    public List<NoteListVO> unlinked(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectList(new LambdaQueryWrapper<NoteInfo>().eq(NoteInfo::getUserId, userId));
        if (notes.isEmpty()) {
            return List.of();
        }
        Set<Long> linkedTargetIds = noteLinkMapper.selectList(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, userId)
                        .select(NoteLink::getTargetNoteId)
        ).stream().map(NoteLink::getTargetNoteId).collect(Collectors.toSet());

        return notes.stream()
                .filter(note -> !linkedTargetIds.contains(note.getId()))
                .map(this::toListVO)
                .toList();
    }

    private void applySort(LambdaQueryWrapper<NoteInfo> queryWrapper, String sortBy) {
        if ("createTime".equalsIgnoreCase(sortBy)) {
            queryWrapper.orderByDesc(NoteInfo::getCreateTime);
            return;
        }
        if ("wordCount".equalsIgnoreCase(sortBy)) {
            queryWrapper.orderByDesc(NoteInfo::getWordCount);
            return;
        }
        if ("viewCount".equalsIgnoreCase(sortBy)) {
            queryWrapper.orderByDesc(NoteInfo::getViewCount);
            return;
        }
        queryWrapper.orderByDesc(NoteInfo::getIsTop).orderByDesc(NoteInfo::getUpdateTime);
    }

    private PageResult<NoteListVO> convertPage(Page<NoteInfo> page) {
        PageResult<NoteListVO> pageResult = new PageResult<>();
        pageResult.setCurrent(page.getCurrent());
        pageResult.setPages(page.getPages());
        pageResult.setTotal(page.getTotal());
        pageResult.setRecords(page.getRecords().stream().map(this::toListVO).toList());
        return pageResult;
    }

    private PageResult<NoteListVO> emptyPageResult(Integer pageNum) {
        PageResult<NoteListVO> pageResult = new PageResult<>();
        pageResult.setCurrent(Long.valueOf(pageNum));
        pageResult.setPages(0L);
        pageResult.setTotal(0L);
        pageResult.setRecords(List.of());
        return pageResult;
    }

    private NoteListVO toListVO(NoteInfo noteInfo) {
        NoteListVO vo = new NoteListVO();
        BeanUtils.copyProperties(noteInfo, vo);
        return vo;
    }

    private NoteVersionListVO toVersionListVO(NoteVersion version) {
        NoteVersionListVO vo = new NoteVersionListVO();
        BeanUtils.copyProperties(version, vo);
        return vo;
    }

    private void createVersionSnapshot(NoteInfo note, String changeType) {
        NoteVersion version = new NoteVersion();
        version.setNoteId(note.getId());
        version.setUserId(note.getUserId());
        version.setTitle(note.getTitle());
        version.setContent(noteContentRepositoryService.readContent(note.getContent()));
        version.setCategoryId(note.getCategoryId());
        version.setCover(note.getCover());
        version.setStatus(note.getStatus());
        version.setIsTop(note.getIsTop());
        version.setIsStarred(note.getIsStarred());
        version.setWordCount(note.getWordCount());
        version.setSummary(note.getSummary());
        version.setVersionNo(nextVersionNo(note.getUserId(), note.getId()));
        version.setChangeType(changeType);
        version.setCreateTime(LocalDateTime.now());
        noteVersionMapper.insert(version);
    }

    private Integer nextVersionNo(Long userId, Long noteId) {
        NoteVersion latest = noteVersionMapper.selectOne(
                new LambdaQueryWrapper<NoteVersion>()
                        .eq(NoteVersion::getUserId, userId)
                        .eq(NoteVersion::getNoteId, noteId)
                        .orderByDesc(NoteVersion::getVersionNo)
                        .last("limit 1")
        );
        return latest == null || latest.getVersionNo() == null ? 1 : latest.getVersionNo() + 1;
    }

    private NoteVersion getOwnedVersion(Long userId, Long noteId, Long versionId) {
        NoteVersion version = noteVersionMapper.selectOne(
                new LambdaQueryWrapper<NoteVersion>()
                        .eq(NoteVersion::getId, versionId)
                        .eq(NoteVersion::getUserId, userId)
                        .eq(NoteVersion::getNoteId, noteId)
        );
        if (version == null) {
            throw new BusinessException(404, "历史版本不存在");
        }
        return version;
    }

    private void hardDeleteNote(NoteInfo note) {
        Long noteId = note.getId();
        noteContentRepositoryService.deleteContent(note.getContent());
        noteInfoMapper.physicalDeleteDeleted(note.getUserId(), noteId);
        noteTagRelationMapper.delete(new LambdaQueryWrapper<NoteTagRelation>().eq(NoteTagRelation::getNoteId, noteId));
        noteLinkMapper.delete(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, note.getUserId())
                        .and(wrapper -> wrapper.eq(NoteLink::getSourceNoteId, noteId).or().eq(NoteLink::getTargetNoteId, noteId))
        );
        noteVersionMapper.delete(
                new LambdaQueryWrapper<NoteVersion>()
                        .eq(NoteVersion::getUserId, note.getUserId())
                        .eq(NoteVersion::getNoteId, noteId)
        );
    }

    private NoteInfo getOwnedNote(Long userId, Long noteId) {
        NoteInfo note = noteInfoMapper.selectById(noteId);
        if (note == null) {
            throw new BusinessException(404, "笔记不存在");
        }
        if (!Objects.equals(note.getUserId(), userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        return note;
    }

    private NoteInfo getOwnedDeletedNote(Long userId, Long noteId) {
        NoteInfo note = noteInfoMapper.selectDeletedById(userId, noteId);
        if (note == null) {
            throw new BusinessException(404, "回收站笔记不存在");
        }
        return note;
    }

    private void syncTagRelations(Long noteId, List<Long> tagIds) {
        noteTagRelationMapper.delete(new LambdaQueryWrapper<NoteTagRelation>().eq(NoteTagRelation::getNoteId, noteId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        Set<Long> uniqueIds = new HashSet<>(tagIds);
        for (Long tagId : uniqueIds) {
            NoteTagRelation relation = new NoteTagRelation();
            relation.setNoteId(noteId);
            relation.setTagId(tagId);
            noteTagRelationMapper.insert(relation);
        }
    }

}

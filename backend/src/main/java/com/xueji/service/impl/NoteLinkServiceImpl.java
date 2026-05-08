package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.dto.note.NoteLinkDTO;
import com.xueji.entity.NoteInfo;
import com.xueji.entity.NoteLink;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.mapper.NoteLinkMapper;
import com.xueji.service.NoteLinkService;
import com.xueji.utils.MarkdownUtils;
import com.xueji.vo.note.LinkedNotesVO;
import com.xueji.vo.note.NoteGraphEdgeVO;
import com.xueji.vo.note.NoteGraphNodeVO;
import com.xueji.vo.note.NoteGraphVO;
import com.xueji.vo.note.NoteListVO;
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
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoteLinkServiceImpl implements NoteLinkService {

    private final NoteInfoMapper noteInfoMapper;
    private final NoteLinkMapper noteLinkMapper;

    @Override
    public NoteGraphVO getGraphData(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .select(NoteInfo::getId, NoteInfo::getTitle, NoteInfo::getCategoryId)
        );

        List<NoteLink> links = noteLinkMapper.selectList(
                new LambdaQueryWrapper<NoteLink>().eq(NoteLink::getUserId, userId)
        );
        Set<Long> visibleNoteIds = notes.stream().map(NoteInfo::getId).collect(Collectors.toSet());
        links = links.stream()
                .filter(link -> visibleNoteIds.contains(link.getSourceNoteId()) && visibleNoteIds.contains(link.getTargetNoteId()))
                .toList();

        Map<Long, Integer> inDegreeMap = new HashMap<>();
        for (NoteLink link : links) {
            inDegreeMap.put(link.getTargetNoteId(), inDegreeMap.getOrDefault(link.getTargetNoteId(), 0) + 1);
        }

        List<NoteGraphNodeVO> nodes = notes.stream().map(note -> {
            NoteGraphNodeVO node = new NoteGraphNodeVO();
            node.setId(note.getId());
            node.setTitle(note.getTitle());
            node.setCategoryId(note.getCategoryId());
            node.setWeight(inDegreeMap.getOrDefault(note.getId(), 0));
            return node;
        }).toList();

        List<NoteGraphEdgeVO> edges = links.stream().map(link -> {
            NoteGraphEdgeVO edge = new NoteGraphEdgeVO();
            edge.setSourceId(link.getSourceNoteId());
            edge.setTargetId(link.getTargetNoteId());
            edge.setLinkText(link.getLinkText());
            return edge;
        }).toList();

        NoteGraphVO graphVO = new NoteGraphVO();
        graphVO.setNodes(nodes);
        graphVO.setEdges(edges);
        return graphVO;
    }

    @Override
    public LinkedNotesVO getLinkedNotes(Long userId, Long noteId) {
        ensureNoteOwnership(userId, noteId);

        List<NoteLink> outgoingLinks = noteLinkMapper.selectList(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, userId)
                        .eq(NoteLink::getSourceNoteId, noteId)
        );
        List<NoteLink> incomingLinks = noteLinkMapper.selectList(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, userId)
                        .eq(NoteLink::getTargetNoteId, noteId)
        );

        LinkedNotesVO linkedNotesVO = new LinkedNotesVO();
        linkedNotesVO.setOutgoing(loadNotesByIds(outgoingLinks.stream().map(NoteLink::getTargetNoteId).toList(), userId));
        linkedNotesVO.setIncoming(loadNotesByIds(incomingLinks.stream().map(NoteLink::getSourceNoteId).toList(), userId));
        return linkedNotesVO;
    }

    @Override
    public List<NoteListVO> getBacklinks(Long userId, Long noteId) {
        ensureNoteOwnership(userId, noteId);
        List<NoteLink> incomingLinks = noteLinkMapper.selectList(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, userId)
                        .eq(NoteLink::getTargetNoteId, noteId)
        );
        return loadNotesByIds(incomingLinks.stream().map(NoteLink::getSourceNoteId).toList(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addLink(Long userId, NoteLinkDTO dto) {
        NoteInfo source = ensureNoteOwnership(userId, dto.getSourceNoteId());
        ensureNoteOwnership(userId, dto.getTargetNoteId());
        if (Objects.equals(dto.getSourceNoteId(), dto.getTargetNoteId())) {
            throw new BusinessException(400, "不能关联同一篇笔记");
        }

        NoteLink exist = noteLinkMapper.selectOne(
                new LambdaQueryWrapper<NoteLink>()
                        .eq(NoteLink::getUserId, userId)
                        .eq(NoteLink::getSourceNoteId, dto.getSourceNoteId())
                        .eq(NoteLink::getTargetNoteId, dto.getTargetNoteId())
                        .last("limit 1")
        );
        if (exist != null) {
            return exist.getId();
        }

        NoteLink noteLink = new NoteLink();
        noteLink.setUserId(userId);
        noteLink.setSourceNoteId(dto.getSourceNoteId());
        noteLink.setTargetNoteId(dto.getTargetNoteId());
        noteLink.setLinkText(dto.getLinkText() == null || dto.getLinkText().isBlank() ? source.getTitle() : dto.getLinkText());
        noteLink.setLinkType("RELATED");
        noteLinkMapper.insert(noteLink);
        return noteLink.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLink(Long userId, Long linkId) {
        NoteLink noteLink = noteLinkMapper.selectById(linkId);
        if (noteLink == null) {
            throw new BusinessException(404, "关联不存在");
        }
        if (!Objects.equals(noteLink.getUserId(), userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        noteLinkMapper.deleteById(linkId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void parseAndSyncLinks(Long noteId, Long userId, String content) {
        ensureNoteOwnership(userId, noteId);
        noteLinkMapper.delete(new LambdaQueryWrapper<NoteLink>().eq(NoteLink::getSourceNoteId, noteId));

        List<String> linkedTitles = MarkdownUtils.extractWikiLinks(content);
        if (linkedTitles.isEmpty()) {
            return;
        }

        List<NoteInfo> userNotes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .in(NoteInfo::getTitle, linkedTitles)
        );
        Map<String, NoteInfo> titleMap = userNotes.stream()
                .collect(Collectors.toMap(NoteInfo::getTitle, Function.identity(), (left, right) -> left));

        Set<Long> insertedTargetIds = new HashSet<>();
        for (String linkedTitle : linkedTitles) {
            NoteInfo target = titleMap.get(linkedTitle);
            if (target == null || Objects.equals(target.getId(), noteId)) {
                continue;
            }
            if (!insertedTargetIds.add(target.getId())) {
                continue;
            }

            NoteLink noteLink = new NoteLink();
            noteLink.setUserId(userId);
            noteLink.setSourceNoteId(noteId);
            noteLink.setTargetNoteId(target.getId());
            noteLink.setLinkText(linkedTitle);
            noteLink.setLinkType("REFERENCE");
            noteLinkMapper.insert(noteLink);
        }
    }

    private NoteInfo ensureNoteOwnership(Long userId, Long noteId) {
        NoteInfo note = noteInfoMapper.selectById(noteId);
        if (note == null) {
            throw new BusinessException(404, "笔记不存在");
        }
        if (!Objects.equals(note.getUserId(), userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        return note;
    }

    private List<NoteListVO> loadNotesByIds(List<Long> noteIds, Long userId) {
        if (noteIds == null || noteIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> distinctIds = noteIds.stream().distinct().toList();
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .in(NoteInfo::getId, distinctIds)
        );
        Map<Long, NoteInfo> map = notes.stream().collect(Collectors.toMap(NoteInfo::getId, Function.identity()));

        List<NoteListVO> result = new ArrayList<>();
        for (Long noteId : distinctIds) {
            NoteInfo note = map.get(noteId);
            if (note == null) {
                continue;
            }
            NoteListVO vo = new NoteListVO();
            BeanUtils.copyProperties(note, vo);
            result.add(vo);
        }
        return result;
    }
}

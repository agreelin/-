package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xueji.entity.BackupRecord;
import com.xueji.entity.NoteCategory;
import com.xueji.entity.NoteInfo;
import com.xueji.entity.NoteLink;
import com.xueji.entity.NoteTag;
import com.xueji.entity.NoteTagRelation;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.BackupRecordMapper;
import com.xueji.mapper.NoteCategoryMapper;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.mapper.NoteLinkMapper;
import com.xueji.mapper.NoteTagMapper;
import com.xueji.mapper.NoteTagRelationMapper;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.BackupService;
import com.xueji.service.NoteContentRepositoryService;
import com.xueji.service.OperationLogService;
import com.xueji.utils.ZipUtils;
import com.xueji.vo.backup.BackupResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BackupServiceImpl implements BackupService {

    private final ObjectMapper objectMapper;
    private final SysUserMapper sysUserMapper;
    private final NoteInfoMapper noteInfoMapper;
    private final NoteCategoryMapper noteCategoryMapper;
    private final NoteTagMapper noteTagMapper;
    private final NoteTagRelationMapper noteTagRelationMapper;
    private final NoteLinkMapper noteLinkMapper;
    private final BackupRecordMapper backupRecordMapper;
    private final OperationLogService operationLogService;
    private final NoteContentRepositoryService noteContentRepositoryService;

    @Value("${backup.temp-dir:./tmp/xueji-backup}")
    private String backupTempDir;

    @Value("${backup.max-file-size-mb:500}")
    private Integer maxBackupSizeMb;

    @Override
    public void exportFullBackup(Long userId, HttpServletResponse response) {
        SysUser user = requireUser(userId);
        BackupData data = loadBackupData(userId);

        Map<String, byte[]> files = new HashMap<>();
        files.put("manifest.json", toJsonBytes(buildManifest(user, data)));
        files.put("data/notes.json", toJsonBytes(data.notes));
        files.put("data/categories.json", toJsonBytes(data.categories));
        files.put("data/tags.json", toJsonBytes(data.tags));
        files.put("data/links.json", toJsonBytes(data.links));
        files.put("data/tag_relations.json", toJsonBytes(data.tagRelations));

        Map<Long, NoteCategory> categoryMap = new HashMap<>();
        for (NoteCategory category : data.categories) {
            categoryMap.put(category.getId(), category);
        }
        for (NoteInfo note : data.notes) {
            String path = "markdown/" + buildCategoryPath(note.getCategoryId(), categoryMap) + "/"
                    + safeFileName(note.getTitle()) + ".md";
            files.put(path, safe(noteContentRepositoryService.readContent(note.getContent())).getBytes(StandardCharsets.UTF_8));
        }

        String filename = "xueji-backup-" + userId + "-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xueji";

        byte[] zipBytes = zipBytes(files);
        writeDownloadResponse(response, filename, zipBytes, "application/octet-stream");

        saveBackupRecord(userId, filename, (long) zipBytes.length, data.notes.size(), "FULL", "SUCCESS");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BackupResultVO importFromBackup(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "备份文件不能为空");
        }
        long maxSize = maxBackupSizeMb.longValue() * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new BusinessException(400, "备份文件过大");
        }

        String extractedDir = null;
        try {
            extractedDir = ZipUtils.extractZip(file, backupTempDir);
            Path basePath = Paths.get(extractedDir);

            Map<String, Object> manifest = readJson(basePath.resolve("manifest.json"), new TypeReference<>() {
            });
            Object platform = manifest.get("platform");
            if (!"xueji".equals(String.valueOf(platform))) {
                throw new BusinessException(400, "非法备份文件：platform 不匹配");
            }

            List<NoteCategory> importCategories = readJson(basePath.resolve("data/categories.json"), new TypeReference<>() {
            });
            List<NoteTag> importTags = readJson(basePath.resolve("data/tags.json"), new TypeReference<>() {
            });
            List<NoteInfo> importNotes = readJson(basePath.resolve("data/notes.json"), new TypeReference<>() {
            });
            List<NoteTagRelation> importRelations = readJson(basePath.resolve("data/tag_relations.json"), new TypeReference<>() {
            });
            List<NoteLink> importLinks = readJson(basePath.resolve("data/links.json"), new TypeReference<>() {
            });

            BackupResultVO result = new BackupResultVO();
            result.setImportedCategories(0);
            result.setImportedTags(0);
            result.setImportedNotes(0);
            result.setSkippedNotes(0);
            result.setFailedNotes(0);

            Map<Long, Long> categoryIdMap = importCategories(userId, importCategories, result);
            Map<Long, Long> tagIdMap = importTags(userId, importTags, result);
            Map<Long, Long> noteIdMap = importNotes(userId, importNotes, categoryIdMap, result);
            importTagRelations(noteIdMap, tagIdMap, importRelations);
            importLinks(userId, noteIdMap, importLinks);

            operationLogService.saveLog(userId, "BACKUP", "IMPORT", "导入备份: " + file.getOriginalFilename());
            return result;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            log.error("导入备份失败", exception);
            throw new BusinessException(500, "导入失败: " + exception.getMessage());
        } finally {
            ZipUtils.deleteDirectory(extractedDir);
        }
    }

    @Override
    public void exportMarkdown(Long userId, HttpServletResponse response) {
        BackupData data = loadBackupData(userId);
        Map<Long, NoteCategory> categoryMap = new HashMap<>();
        for (NoteCategory category : data.categories) {
            categoryMap.put(category.getId(), category);
        }

        Map<String, byte[]> files = new HashMap<>();
        for (NoteInfo note : data.notes) {
            String path = buildCategoryPath(note.getCategoryId(), categoryMap) + "/"
                    + safeFileName(note.getTitle()) + ".md";
            files.put(path, safe(noteContentRepositoryService.readContent(note.getContent())).getBytes(StandardCharsets.UTF_8));
        }

        String filename = "xueji-markdown-" + userId + "-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".zip";
        byte[] zipBytes = zipBytes(files);
        writeDownloadResponse(response, filename, zipBytes, "application/zip");
    }

    @Override
    public List<BackupRecord> records(Long userId) {
        return backupRecordMapper.selectList(
                new LambdaQueryWrapper<BackupRecord>()
                        .eq(BackupRecord::getUserId, userId)
                        .orderByDesc(BackupRecord::getCreateTime)
        );
    }

    private BackupData loadBackupData(Long userId) {
        BackupData data = new BackupData();
        data.notes = noteInfoMapper.selectList(new LambdaQueryWrapper<NoteInfo>().eq(NoteInfo::getUserId, userId));
        for (NoteInfo note : data.notes) {
            note.setContent(noteContentRepositoryService.readContent(note.getContent()));
        }
        data.categories = noteCategoryMapper.selectList(new LambdaQueryWrapper<NoteCategory>().eq(NoteCategory::getUserId, userId));
        data.tags = noteTagMapper.selectList(new LambdaQueryWrapper<NoteTag>().eq(NoteTag::getUserId, userId));
        data.links = noteLinkMapper.selectList(new LambdaQueryWrapper<NoteLink>().eq(NoteLink::getUserId, userId));

        List<Long> noteIds = data.notes.stream().map(NoteInfo::getId).toList();
        if (noteIds.isEmpty()) {
            data.tagRelations = new ArrayList<>();
        } else {
            data.tagRelations = noteTagRelationMapper.selectList(
                    new LambdaQueryWrapper<NoteTagRelation>().in(NoteTagRelation::getNoteId, noteIds)
            );
        }
        return data;
    }

    private Map<String, Object> buildManifest(SysUser user, BackupData data) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("noteCount", data.notes.size());
        stats.put("categoryCount", data.categories.size());
        stats.put("tagCount", data.tags.size());
        stats.put("linkCount", data.links.size());

        Map<String, Object> manifest = new HashMap<>();
        manifest.put("version", "1.0");
        manifest.put("platform", "xueji");
        manifest.put("exportTime", LocalDateTime.now().toString());
        manifest.put("userId", user.getId());
        manifest.put("nickname", user.getNickname());
        manifest.put("stats", stats);
        return manifest;
    }

    private byte[] zipBytes(Map<String, byte[]> files) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ZipUtils.createZip(files, outputStream);
            return outputStream.toByteArray();
        } catch (Exception exception) {
            throw new BusinessException(500, "打包失败");
        }
    }

    private void writeDownloadResponse(HttpServletResponse response, String filename, byte[] data, String contentType) {
        try {
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(contentType);
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=" + new String(filename.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1));
            response.getOutputStream().write(data);
            response.getOutputStream().flush();
        } catch (Exception exception) {
            throw new BusinessException(500, "下载失败");
        }
    }

    private void saveBackupRecord(Long userId, String fileName, Long fileSize, Integer noteCount, String type, String status) {
        BackupRecord record = new BackupRecord();
        record.setUserId(userId);
        record.setFileName(fileName);
        record.setFileSize(fileSize);
        record.setNoteCount(noteCount);
        record.setBackupType(type);
        record.setStatus(status);
        record.setCreateTime(LocalDateTime.now());
        backupRecordMapper.insert(record);
    }

    private Map<Long, Long> importCategories(Long userId, List<NoteCategory> importCategories, BackupResultVO result) {
        List<NoteCategory> existing = noteCategoryMapper.selectList(
                new LambdaQueryWrapper<NoteCategory>().eq(NoteCategory::getUserId, userId)
        );
        Map<String, NoteCategory> byName = new HashMap<>();
        for (NoteCategory item : existing) {
            byName.put(item.getName(), item);
        }

        Map<Long, Long> idMap = new HashMap<>();
        for (NoteCategory item : importCategories) {
            NoteCategory exist = byName.get(item.getName());
            if (exist != null) {
                idMap.put(item.getId(), exist.getId());
                continue;
            }
            NoteCategory category = new NoteCategory();
            category.setUserId(userId);
            category.setParentId(0L);
            category.setName(item.getName());
            category.setIcon(item.getIcon());
            category.setSortOrder(item.getSortOrder() == null ? 0 : item.getSortOrder());
            noteCategoryMapper.insert(category);
            byName.put(category.getName(), category);
            idMap.put(item.getId(), category.getId());
            result.setImportedCategories(result.getImportedCategories() + 1);
        }

        for (NoteCategory item : importCategories) {
            Long newId = idMap.get(item.getId());
            if (newId == null) {
                continue;
            }
            Long oldParent = item.getParentId() == null ? 0L : item.getParentId();
            Long newParent = oldParent == 0 ? 0L : idMap.getOrDefault(oldParent, 0L);
            NoteCategory update = noteCategoryMapper.selectById(newId);
            if (update != null) {
                update.setParentId(newParent);
                noteCategoryMapper.updateById(update);
            }
        }
        return idMap;
    }

    private Map<Long, Long> importTags(Long userId, List<NoteTag> importTags, BackupResultVO result) {
        List<NoteTag> existing = noteTagMapper.selectList(
                new LambdaQueryWrapper<NoteTag>().eq(NoteTag::getUserId, userId)
        );
        Map<String, NoteTag> byName = new HashMap<>();
        for (NoteTag item : existing) {
            byName.put(item.getName(), item);
        }

        Map<Long, Long> idMap = new HashMap<>();
        for (NoteTag item : importTags) {
            NoteTag exist = byName.get(item.getName());
            if (exist != null) {
                idMap.put(item.getId(), exist.getId());
                continue;
            }
            NoteTag tag = new NoteTag();
            tag.setUserId(userId);
            tag.setName(item.getName());
            tag.setColor(item.getColor());
            noteTagMapper.insert(tag);
            byName.put(tag.getName(), tag);
            idMap.put(item.getId(), tag.getId());
            result.setImportedTags(result.getImportedTags() + 1);
        }
        return idMap;
    }

    private Map<Long, Long> importNotes(Long userId,
                                         List<NoteInfo> importNotes,
                                         Map<Long, Long> categoryIdMap,
                                         BackupResultVO result) {
        List<NoteInfo> existing = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .select(NoteInfo::getId, NoteInfo::getTitle, NoteInfo::getCreateTime)
        );

        Set<String> noteKeySet = new HashSet<>();
        for (NoteInfo note : existing) {
            noteKeySet.add(noteUniqueKey(note.getTitle(), note.getCreateTime() == null ? null : note.getCreateTime().toString()));
        }

        Map<Long, Long> noteIdMap = new HashMap<>();
        for (NoteInfo item : importNotes) {
            try {
                String key = noteUniqueKey(item.getTitle(), item.getCreateTime() == null ? null : item.getCreateTime().toString());
                if (noteKeySet.contains(key)) {
                    result.setSkippedNotes(result.getSkippedNotes() + 1);
                    continue;
                }

                NoteInfo note = new NoteInfo();
                BeanUtils.copyProperties(item, note);
                note.setId(null);
                note.setUserId(userId);
                note.setCategoryId(categoryIdMap.getOrDefault(item.getCategoryId(), 0L));
                noteInfoMapper.insert(note);
                noteIdMap.put(item.getId(), note.getId());
                noteKeySet.add(key);
                result.setImportedNotes(result.getImportedNotes() + 1);
            } catch (Exception exception) {
                result.setFailedNotes(result.getFailedNotes() + 1);
            }
        }
        return noteIdMap;
    }

    private void importTagRelations(Map<Long, Long> noteIdMap,
                                    Map<Long, Long> tagIdMap,
                                    List<NoteTagRelation> importRelations) {
        for (NoteTagRelation relation : importRelations) {
            Long newNoteId = noteIdMap.get(relation.getNoteId());
            Long newTagId = tagIdMap.get(relation.getTagId());
            if (newNoteId == null || newTagId == null) {
                continue;
            }

            long exists = noteTagRelationMapper.selectCount(
                    new LambdaQueryWrapper<NoteTagRelation>()
                            .eq(NoteTagRelation::getNoteId, newNoteId)
                            .eq(NoteTagRelation::getTagId, newTagId)
            );
            if (exists > 0) {
                continue;
            }

            NoteTagRelation newRelation = new NoteTagRelation();
            newRelation.setNoteId(newNoteId);
            newRelation.setTagId(newTagId);
            noteTagRelationMapper.insert(newRelation);
        }
    }

    private void importLinks(Long userId, Map<Long, Long> noteIdMap, List<NoteLink> importLinks) {
        for (NoteLink item : importLinks) {
            Long newSource = noteIdMap.get(item.getSourceNoteId());
            Long newTarget = noteIdMap.get(item.getTargetNoteId());
            if (newSource == null || newTarget == null || Objects.equals(newSource, newTarget)) {
                continue;
            }

            long exists = noteLinkMapper.selectCount(
                    new LambdaQueryWrapper<NoteLink>()
                            .eq(NoteLink::getUserId, userId)
                            .eq(NoteLink::getSourceNoteId, newSource)
                            .eq(NoteLink::getTargetNoteId, newTarget)
            );
            if (exists > 0) {
                continue;
            }

            NoteLink link = new NoteLink();
            link.setUserId(userId);
            link.setSourceNoteId(newSource);
            link.setTargetNoteId(newTarget);
            link.setLinkText(item.getLinkText());
            link.setLinkType(item.getLinkType());
            noteLinkMapper.insert(link);
        }
    }

    private <T> T readJson(Path path, TypeReference<T> typeReference) {
        try {
            if (!Files.exists(path)) {
                if (typeReference.getType().getTypeName().contains("List")) {
                    return objectMapper.readValue("[]", typeReference);
                }
                return objectMapper.readValue("{}", typeReference);
            }
            return objectMapper.readValue(path.toFile(), typeReference);
        } catch (Exception exception) {
            throw new BusinessException(500, "读取备份数据失败: " + path.getFileName());
        }
    }

    private byte[] toJsonBytes(Object object) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(object);
        } catch (Exception exception) {
            throw new BusinessException(500, "序列化失败");
        }
    }

    private SysUser requireUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private String buildCategoryPath(Long categoryId, Map<Long, NoteCategory> categoryMap) {
        if (categoryId == null || categoryId == 0 || !categoryMap.containsKey(categoryId)) {
            return "未分类";
        }
        List<String> names = new ArrayList<>();
        Long currentId = categoryId;
        int guard = 0;
        while (currentId != null && currentId > 0 && guard < 30) {
            NoteCategory current = categoryMap.get(currentId);
            if (current == null) {
                break;
            }
            names.add(0, safeFileName(current.getName()));
            currentId = current.getParentId();
            guard++;
        }
        return names.isEmpty() ? "未分类" : String.join("/", names);
    }

    private String safeFileName(String text) {
        String value = safe(text);
        value = value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (value.isBlank()) {
            return "未命名";
        }
        return value;
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private String noteUniqueKey(String title, String createTime) {
        return safe(title) + "|" + safe(createTime);
    }

    private static class BackupData {
        private List<NoteInfo> notes;
        private List<NoteCategory> categories;
        private List<NoteTag> tags;
        private List<NoteTagRelation> tagRelations;
        private List<NoteLink> links;
    }
}

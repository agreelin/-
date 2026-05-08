package com.xueji.service.impl;

import com.xueji.service.NoteContentRepositoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Service
public class NoteContentRepositoryServiceImpl implements NoteContentRepositoryService {

    private static final String POINTER_PREFIX = "@repo:";

    @Value("${app.note-repo-dir:./tmp/note-repo}")
    private String noteRepoDir;

    @Override
    public String saveContent(Long userId, Long noteId, String content) {
        String relativePath = "user_" + userId + "/note_" + noteId + ".md";
        Path root = Path.of(noteRepoDir).toAbsolutePath().normalize();
        Path filePath = root.resolve(relativePath).normalize();
        try {
            Files.createDirectories(filePath.getParent());
            Files.writeString(filePath, safe(content), StandardCharsets.UTF_8);
            return POINTER_PREFIX + relativePath.replace('\\', '/');
        } catch (Exception exception) {
            throw new RuntimeException("写入笔记仓库失败", exception);
        }
    }

    @Override
    public String readContent(String dbContent) {
        String value = safe(dbContent);
        if (!value.startsWith(POINTER_PREFIX)) {
            return value;
        }
        String relativePath = value.substring(POINTER_PREFIX.length());
        Path root = Path.of(noteRepoDir).toAbsolutePath().normalize();
        Path filePath = root.resolve(relativePath).normalize();
        try {
            if (!filePath.startsWith(root) || !Files.exists(filePath)) {
                return "";
            }
            return Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (Exception exception) {
            log.warn("读取笔记仓库内容失败: {}", relativePath, exception);
            return "";
        }
    }

    @Override
    public void deleteContent(String dbContent) {
        String value = safe(dbContent);
        if (!value.startsWith(POINTER_PREFIX)) {
            return;
        }
        String relativePath = value.substring(POINTER_PREFIX.length());
        Path root = Path.of(noteRepoDir).toAbsolutePath().normalize();
        Path filePath = root.resolve(relativePath).normalize();
        try {
            if (filePath.startsWith(root)) {
                Files.deleteIfExists(filePath);
            }
        } catch (Exception exception) {
            log.warn("删除笔记仓库内容失败: {}", relativePath, exception);
        }
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }
}


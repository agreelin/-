package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.entity.NoteAsset;
import com.xueji.entity.NoteInfo;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.NoteAssetMapper;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.service.NoteAssetService;
import com.xueji.vo.note.NoteAssetVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NoteAssetServiceImpl implements NoteAssetService {

    private final NoteAssetMapper noteAssetMapper;
    private final NoteInfoMapper noteInfoMapper;

    @Value("${app.upload-dir:./tmp/uploads}")
    private String uploadDir;

    @Override
    public NoteAssetVO uploadAsset(Long userId, Long noteId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }
        if (noteId != null) {
            NoteInfo note = noteInfoMapper.selectById(noteId);
            if (note == null || !Objects.equals(note.getUserId(), userId)) {
                throw new BusinessException(404, "笔记不存在");
            }
        }

        String originalName = file.getOriginalFilename();
        String fileExt = getFileExt(originalName);
        String mimeType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        String assetType = resolveAssetType(mimeType, fileExt);

        String dateDir = LocalDate.now().toString();
        String fileName = "n" + (noteId == null ? 0 : noteId) + "_"
                + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().replace("-", "") + fileExt;
        Path targetDir = Path.of(uploadDir, "note-assets", "user_" + userId, dateDir).toAbsolutePath().normalize();
        Path targetPath = targetDir.resolve(fileName).normalize();

        try {
            Files.createDirectories(targetDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception exception) {
            throw new BusinessException(500, "文件保存失败");
        }

        String relativePath = Path.of("note-assets", "user_" + userId, dateDir, fileName).toString().replace('\\', '/');
        String accessUrl = "/uploads/" + relativePath;

        NoteAsset asset = new NoteAsset();
        asset.setUserId(userId);
        asset.setNoteId(noteId);
        asset.setAssetType(assetType);
        asset.setOriginName(originalName);
        asset.setMimeType(mimeType);
        asset.setFileExt(fileExt);
        asset.setFileSize(file.getSize());
        asset.setFilePath(relativePath);
        asset.setAccessUrl(accessUrl);
        asset.setSha256(buildSha256(file));
        asset.setStorageType("local");
        noteAssetMapper.insert(asset);

        NoteAssetVO vo = new NoteAssetVO();
        vo.setId(asset.getId());
        vo.setNoteId(noteId);
        vo.setAssetType(assetType);
        vo.setOriginName(originalName);
        vo.setMimeType(mimeType);
        vo.setFileSize(file.getSize());
        vo.setAccessUrl(accessUrl);
        vo.setMarkdown(buildMarkdown(assetType, accessUrl, originalName));
        return vo;
    }

    private String buildSha256(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return DigestUtils.md5DigestAsHex(inputStream);
        } catch (Exception exception) {
            return "";
        }
    }

    private String buildMarkdown(String assetType, String url, String fileName) {
        if ("image".equals(assetType)) {
            return "![" + safe(fileName) + "](" + url + ")";
        }
        if ("video".equals(assetType)) {
            return "<video controls src=\"" + url + "\"></video>";
        }
        if ("audio".equals(assetType)) {
            return "<audio controls src=\"" + url + "\"></audio>";
        }
        return "[" + safe(fileName) + "](" + url + ")";
    }

    private String resolveAssetType(String mimeType, String ext) {
        String mime = mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT);
        if (mime.startsWith("image/")) {
            return "image";
        }
        if (mime.startsWith("video/")) {
            return "video";
        }
        if (mime.startsWith("audio/")) {
            return "audio";
        }
        if (".mp4".equals(ext) || ".webm".equals(ext) || ".mov".equals(ext)) {
            return "video";
        }
        if (".mp3".equals(ext) || ".wav".equals(ext) || ".m4a".equals(ext) || ".ogg".equals(ext) || ".flac".equals(ext)) {
            return "audio";
        }
        return "file";
    }

    private String getFileExt(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        String ext = fileName.substring(fileName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (ext.length() > 10) {
            return "";
        }
        return ext;
    }

    private String safe(String value) {
        return value == null ? "file" : value;
    }
}

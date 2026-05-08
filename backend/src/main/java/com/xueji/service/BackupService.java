package com.xueji.service;

import com.xueji.entity.BackupRecord;
import com.xueji.vo.backup.BackupResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface BackupService {

    void exportFullBackup(Long userId, HttpServletResponse response);

    BackupResultVO importFromBackup(Long userId, MultipartFile file);

    void exportMarkdown(Long userId, HttpServletResponse response);

    List<BackupRecord> records(Long userId);
}

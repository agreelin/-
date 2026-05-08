package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.entity.BackupRecord;
import com.xueji.service.BackupService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.backup.BackupResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/backup")
@RequiredArgsConstructor
public class BackupController {

    private final BackupService backupService;

    @GetMapping("/export")
    public void export(HttpServletResponse response) {
        Long userId = SecurityUtils.getCurrentUserId();
        backupService.exportFullBackup(userId, response);
    }

    @PostMapping("/import")
    public Result<BackupResultVO> importBackup(@RequestParam("file") MultipartFile file) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(backupService.importFromBackup(userId, file));
    }

    @GetMapping("/export/markdown")
    public void exportMarkdown(HttpServletResponse response) {
        Long userId = SecurityUtils.getCurrentUserId();
        backupService.exportMarkdown(userId, response);
    }

    @GetMapping("/records")
    public Result<List<BackupRecord>> records() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(backupService.records(userId));
    }
}

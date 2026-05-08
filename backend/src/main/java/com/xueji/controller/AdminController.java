package com.xueji.controller;

import com.xueji.common.PageResult;
import com.xueji.common.Result;
import com.xueji.dto.admin.AdminLoginDTO;
import com.xueji.service.AdminService;
import com.xueji.vo.admin.AdminBackupRecordVO;
import com.xueji.vo.admin.AdminOperationLogVO;
import com.xueji.vo.admin.AdminOverviewVO;
import com.xueji.vo.admin.AdminUserVO;
import com.xueji.vo.user.LoginVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @PostMapping("/auth/login")
    public Result<LoginVO> login(@RequestBody @Valid AdminLoginDTO dto) {
        return Result.success(adminService.login(dto));
    }

    @GetMapping("/overview")
    public Result<AdminOverviewVO> overview() {
        return Result.success(adminService.overview());
    }

    @GetMapping("/users")
    public Result<PageResult<AdminUserVO>> users(@RequestParam(value = "keyword", required = false) String keyword,
                                                 @RequestParam(value = "status", required = false) Integer status,
                                                 @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                 @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(adminService.users(keyword, status, pageNum, pageSize));
    }

    @PatchMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body, Authentication authentication) {
        adminService.updateUserStatus(id, body.get("status"), getAdminUserId(authentication));
        return Result.success();
    }

    @GetMapping("/operation-logs")
    public Result<PageResult<AdminOperationLogVO>> operationLogs(@RequestParam(value = "keyword", required = false) String keyword,
                                                                 @RequestParam(value = "module", required = false) String module,
                                                                 @RequestParam(value = "operation", required = false) String operation,
                                                                 @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                                 @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.success(adminService.operationLogs(keyword, module, operation, pageNum, pageSize));
    }

    @PostMapping("/operation-logs/backup")
    public Result<AdminBackupRecordVO> backupOperationLogs(Authentication authentication) {
        return Result.success(adminService.backupOperationLogs(getAdminUserId(authentication)));
    }

    @GetMapping("/backups")
    public Result<List<AdminBackupRecordVO>> backupRecords() {
        return Result.success(adminService.backupRecords());
    }

    @GetMapping("/backups/{id}/download")
    public void downloadBackup(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Path path = adminService.resolveBackupPath(id);
        String fileName = path.getFileName().toString();
        response.setContentType(MediaType.TEXT_PLAIN_VALUE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        Files.copy(path, response.getOutputStream());
    }

    private Long getAdminUserId(Authentication authentication) {
        return Long.valueOf(String.valueOf(authentication.getPrincipal()));
    }
}

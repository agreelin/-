package com.xueji.service;

import com.xueji.common.PageResult;
import com.xueji.dto.admin.AdminLoginDTO;
import com.xueji.vo.admin.AdminBackupRecordVO;
import com.xueji.vo.admin.AdminOperationLogVO;
import com.xueji.vo.admin.AdminOverviewVO;
import com.xueji.vo.admin.AdminUserVO;
import com.xueji.vo.user.LoginVO;

import java.nio.file.Path;
import java.util.List;

public interface AdminService {
    LoginVO login(AdminLoginDTO dto);

    AdminOverviewVO overview();

    PageResult<AdminUserVO> users(String keyword, Integer status, Integer pageNum, Integer pageSize);

    void updateUserStatus(Long userId, Integer status, Long adminUserId);

    PageResult<AdminOperationLogVO> operationLogs(String keyword, String module, String operation, Integer pageNum, Integer pageSize);

    AdminBackupRecordVO backupOperationLogs(Long adminUserId);

    List<AdminBackupRecordVO> backupRecords();

    Path resolveBackupPath(Long backupId);
}

package com.xueji.vo.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminBackupRecordVO {
    private Long id;
    private Long adminUserId;
    private String backupType;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String status;
    private LocalDateTime createTime;
}

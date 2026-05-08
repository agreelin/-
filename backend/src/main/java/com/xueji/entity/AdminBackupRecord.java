package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("admin_backup_record")
public class AdminBackupRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long adminUserId;
    private String backupType;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String status;
    private LocalDateTime createTime;
}

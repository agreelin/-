package com.xueji.vo.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminOperationLogVO {
    private Long id;
    private Long userId;
    private String username;
    private String email;
    private String module;
    private String operation;
    private String detail;
    private String ip;
    private LocalDateTime createTime;
}

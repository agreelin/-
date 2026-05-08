package com.xueji.vo.admin;

import lombok.Data;

@Data
public class AdminOverviewVO {
    private Long totalUsers;
    private Long enabledUsers;
    private Long disabledUsers;
    private Long todayRegisteredUsers;
    private Long totalOperationLogs;
    private Long todayOperationLogs;
}

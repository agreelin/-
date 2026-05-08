package com.xueji.service;

public interface OperationLogService {

    void saveLog(Long userId, String module, String operation, String detail);
}

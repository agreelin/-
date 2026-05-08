package com.xueji.service.impl;

import com.xueji.entity.OperationLog;
import com.xueji.mapper.OperationLogMapper;
import com.xueji.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;

    @Override
    public void saveLog(Long userId, String module, String operation, String detail) {
        OperationLog operationLog = new OperationLog();
        operationLog.setUserId(userId);
        operationLog.setModule(module);
        operationLog.setOperation(operation);
        operationLog.setDetail(detail);
        operationLogMapper.insert(operationLog);
    }
}

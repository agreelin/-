package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.entity.UserLoginLog;
import com.xueji.mapper.UserLoginLogMapper;
import com.xueji.service.LoginLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class LoginLogServiceImpl implements LoginLogService {

    private final UserLoginLogMapper userLoginLogMapper;

    @Override
    @Async
    public void recordLogin(Long userId) {
        LocalDate currentDate = LocalDate.now();
        LambdaQueryWrapper<UserLoginLog> queryWrapper = new LambdaQueryWrapper<UserLoginLog>()
                .eq(UserLoginLog::getUserId, userId)
                .eq(UserLoginLog::getLoginDate, currentDate)
                .last("limit 1");

        UserLoginLog userLoginLog = userLoginLogMapper.selectOne(queryWrapper);
        if (userLoginLog == null) {
            UserLoginLog loginLog = new UserLoginLog();
            loginLog.setUserId(userId);
            loginLog.setLoginDate(currentDate);
            loginLog.setLoginCount(1);
            userLoginLogMapper.insert(loginLog);
            return;
        }
        userLoginLog.setLoginCount(userLoginLog.getLoginCount() + 1);
        userLoginLogMapper.updateById(userLoginLog);
    }
}

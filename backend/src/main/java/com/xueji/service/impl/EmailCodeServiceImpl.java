package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.entity.EmailVerificationCode;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.EmailVerificationCodeMapper;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.EmailCodeService;
import com.xueji.service.MailSendService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private static final String SCENE_REGISTER = "REGISTER";
    private static final int CODE_EXPIRE_MINUTES = 5;
    private static final int SEND_INTERVAL_SECONDS = 60;
    private static final int EMAIL_DAILY_LIMIT = 10;
    private static final int IP_DAILY_LIMIT = 30;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmailVerificationCodeMapper emailVerificationCodeMapper;
    private final SysUserMapper sysUserMapper;
    private final MailSendService mailSendService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendRegisterCode(String email, String sendIp) {
        String normalizedEmail = normalizeEmail(email);
        ensureEmailAvailable(normalizedEmail);

        LocalDateTime now = LocalDateTime.now();
        EmailVerificationCode latest = emailVerificationCodeMapper.selectOne(
                new LambdaQueryWrapper<EmailVerificationCode>()
                        .eq(EmailVerificationCode::getEmail, normalizedEmail)
                        .eq(EmailVerificationCode::getScene, SCENE_REGISTER)
                        .orderByDesc(EmailVerificationCode::getCreateTime)
                        .last("limit 1")
        );
        if (latest != null && latest.getCreateTime() != null
                && latest.getCreateTime().plusSeconds(SEND_INTERVAL_SECONDS).isAfter(now)) {
            throw new BusinessException(429, "验证码发送过于频繁，请1分钟后再试");
        }

        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        Long emailSendCount = emailVerificationCodeMapper.selectCount(
                new LambdaQueryWrapper<EmailVerificationCode>()
                        .eq(EmailVerificationCode::getEmail, normalizedEmail)
                        .eq(EmailVerificationCode::getScene, SCENE_REGISTER)
                        .ge(EmailVerificationCode::getCreateTime, todayStart)
        );
        if (emailSendCount >= EMAIL_DAILY_LIMIT) {
            throw new BusinessException(429, "该邮箱今日验证码发送次数已达上限");
        }

        if (sendIp != null && !sendIp.isBlank()) {
            Long ipSendCount = emailVerificationCodeMapper.selectCount(
                    new LambdaQueryWrapper<EmailVerificationCode>()
                            .eq(EmailVerificationCode::getSendIp, sendIp)
                            .eq(EmailVerificationCode::getScene, SCENE_REGISTER)
                            .ge(EmailVerificationCode::getCreateTime, todayStart)
            );
            if (ipSendCount >= IP_DAILY_LIMIT) {
                throw new BusinessException(429, "当前网络今日验证码发送次数已达上限");
            }
        }

        String code = generateCode();
        EmailVerificationCode record = new EmailVerificationCode();
        record.setEmail(normalizedEmail);
        record.setCode(code);
        record.setScene(SCENE_REGISTER);
        record.setUsed(0);
        record.setSendIp(sendIp);
        record.setExpireTime(now.plusMinutes(CODE_EXPIRE_MINUTES));
        record.setCreateTime(now);
        record.setUpdateTime(now);
        emailVerificationCodeMapper.insert(record);

        mailSendService.sendRegisterCode(normalizedEmail, code, CODE_EXPIRE_MINUTES);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void verifyRegisterCode(String email, String code) {
        String normalizedEmail = normalizeEmail(email);
        LocalDateTime now = LocalDateTime.now();
        EmailVerificationCode record = emailVerificationCodeMapper.selectOne(
                new LambdaQueryWrapper<EmailVerificationCode>()
                        .eq(EmailVerificationCode::getEmail, normalizedEmail)
                        .eq(EmailVerificationCode::getScene, SCENE_REGISTER)
                        .eq(EmailVerificationCode::getCode, code)
                        .eq(EmailVerificationCode::getUsed, 0)
                        .orderByDesc(EmailVerificationCode::getCreateTime)
                        .last("limit 1")
        );

        if (record == null) {
            throw new BusinessException(400, "邮箱验证码错误");
        }
        if (record.getExpireTime() == null || record.getExpireTime().isBefore(now)) {
            throw new BusinessException(400, "邮箱验证码已过期");
        }

        record.setUsed(1);
        record.setVerifyTime(now);
        record.setUpdateTime(now);
        emailVerificationCodeMapper.updateById(record);
    }

    private void ensureEmailAvailable(String email) {
        SysUser existingUser = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getEmail, email)
                        .last("limit 1")
        );
        if (existingUser != null) {
            throw new BusinessException("邮箱已被占用");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String generateCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }
}

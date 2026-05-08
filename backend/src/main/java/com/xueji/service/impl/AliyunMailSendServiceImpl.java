package com.xueji.service.impl;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.dm.model.v20151123.SingleSendMailRequest;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import com.aliyuncs.profile.IClientProfile;
import com.xueji.exception.BusinessException;
import com.xueji.service.MailSendService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AliyunMailSendServiceImpl implements MailSendService {

    private static final String ACCESS_KEY_ID = "LTAI5t9G2jUkD4DJphjEdadp";
    private static final String ACCESS_KEY_SECRET = "zuJpploMzZZGaLiLqgIlUACtDLlxQp";
    private static final String REGION_ID = "cn-hangzhou";
    private static final String ACCOUNT_NAME = "regemail@agreelin.top";
    private static final String FROM_ALIAS = "";
    private static final String SUBJECT = "注册验证码";
    private static final String TAG_NAME = "register";

    private final IAcsClient client;

    public AliyunMailSendServiceImpl() {
        IClientProfile profile = DefaultProfile.getProfile(REGION_ID, ACCESS_KEY_ID, ACCESS_KEY_SECRET);
        this.client = new DefaultAcsClient(profile);
    }

    @Override
    public void sendRegisterCode(String email, String code, int expireMinutes) {
        SingleSendMailRequest request = new SingleSendMailRequest();
        request.setAccountName(ACCOUNT_NAME);
        request.setAddressType(1);
        request.setReplyToAddress(false);
        request.setToAddress(email);
        request.setSubject(SUBJECT);
        request.setFromAlias(FROM_ALIAS);
        request.setTagName(TAG_NAME);
        request.setHtmlBody(buildHtmlBody(code, expireMinutes));
        request.setTextBody(buildTextBody(code, expireMinutes));

        try {
            client.getAcsResponse(request);
        } catch (ClientException exception) {
            log.error("Failed to send register email code to {}", email, exception);
            throw new BusinessException(500, "验证码邮件发送失败，请稍后重试");
        }
    }

    private String buildHtmlBody(String code, int expireMinutes) {
        return "<div style=\"font-family:Arial,'Microsoft YaHei',sans-serif;line-height:1.8;color:#222;\">"
                + "<h2>学迹注册验证码</h2>"
                + "<p>你的注册验证码为：</p>"
                + "<p style=\"font-size:28px;font-weight:700;letter-spacing:6px;color:#e8834a;\">" + code + "</p>"
                + "<p>验证码 " + expireMinutes + " 分钟内有效，请勿泄露给他人。</p>"
                + "<p>如非本人操作，请忽略本邮件。</p>"
                + "</div>";
    }

    private String buildTextBody(String code, int expireMinutes) {
        return "学迹注册验证码：" + code + "。验证码 " + expireMinutes + " 分钟内有效，请勿泄露给他人。";
    }
}

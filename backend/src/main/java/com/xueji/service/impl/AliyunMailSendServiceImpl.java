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

    private static final String ACCESS_KEY_ID = System.getenv().getOrDefault("ALIYUN_MAIL_ACCESS_KEY_ID", "");
    private static final String ACCESS_KEY_SECRET = System.getenv().getOrDefault("ALIYUN_MAIL_ACCESS_KEY_SECRET", "");
    private static final String REGION_ID = System.getenv().getOrDefault("ALIYUN_MAIL_REGION_ID", "cn-hangzhou");
    private static final String ACCOUNT_NAME = System.getenv().getOrDefault("ALIYUN_MAIL_ACCOUNT_NAME", "");
    private static final String FROM_ALIAS = System.getenv().getOrDefault("ALIYUN_MAIL_FROM_ALIAS", "");
    private static final String SUBJECT = System.getenv().getOrDefault("ALIYUN_MAIL_SUBJECT", "Registration verification code");
    private static final String TAG_NAME = System.getenv().getOrDefault("ALIYUN_MAIL_TAG_NAME", "register");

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
            throw new BusinessException(500, "Verification email failed to send, please try again later");
        }
    }

    private String buildHtmlBody(String code, int expireMinutes) {
        return "<div style=\"font-family:Arial,'Microsoft YaHei',sans-serif;line-height:1.8;color:#222;\">"
                + "<h2>Xueji registration verification code</h2>"
                + "<p>Your verification code is:</p>"
                + "<p style=\"font-size:28px;font-weight:700;letter-spacing:6px;color:#e8834a;\">" + code + "</p>"
                + "<p>The code is valid for " + expireMinutes + " minutes. Do not share it with others.</p>"
                + "<p>If this was not your action, ignore this email.</p>"
                + "</div>";
    }

    private String buildTextBody(String code, int expireMinutes) {
        return "Xueji registration verification code: " + code + ". The code is valid for "
                + expireMinutes + " minutes. Do not share it with others.";
    }
}

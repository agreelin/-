package com.xueji.service;

public interface MailSendService {

    void sendRegisterCode(String email, String code, int expireMinutes);
}

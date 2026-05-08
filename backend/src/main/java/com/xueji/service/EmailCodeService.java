package com.xueji.service;

public interface EmailCodeService {

    void sendRegisterCode(String email, String sendIp);

    void verifyRegisterCode(String email, String code);
}

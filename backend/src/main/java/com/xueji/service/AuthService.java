package com.xueji.service;

import com.xueji.dto.user.UserLoginDTO;
import com.xueji.dto.user.UserRegisterDTO;
import com.xueji.vo.user.LoginVO;

public interface AuthService {

    void register(UserRegisterDTO dto);

    LoginVO login(UserLoginDTO dto);
}

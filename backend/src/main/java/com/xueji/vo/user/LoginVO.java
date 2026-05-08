package com.xueji.vo.user;

import lombok.Data;

@Data
public class LoginVO {
    private String token;
    private UserVO userInfo;
}

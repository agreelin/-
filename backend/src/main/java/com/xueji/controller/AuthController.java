package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.user.EmailCodeSendDTO;
import com.xueji.dto.user.UserLoginDTO;
import com.xueji.dto.user.UserRegisterDTO;
import com.xueji.service.AuthService;
import com.xueji.service.EmailCodeService;
import com.xueji.vo.user.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailCodeService emailCodeService;

    @PostMapping("/email-code/send")
    public Result<Void> sendEmailCode(@RequestBody @Valid EmailCodeSendDTO dto, HttpServletRequest request) {
        emailCodeService.sendRegisterCode(dto.getEmail(), getClientIp(request));
        return Result.success();
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody @Valid UserRegisterDTO dto) {
        authService.register(dto);
        return Result.success();
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid UserLoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    private String getClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}

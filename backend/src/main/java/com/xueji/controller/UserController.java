package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.user.AiShortcutDTO;
import com.xueji.dto.user.UserPasswordDTO;
import com.xueji.dto.user.UserUpdateDTO;
import com.xueji.service.UserService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.user.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/info")
    public Result<UserVO> info() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(userService.getCurrentUserInfo(userId));
    }

    @PutMapping("/info")
    public Result<Void> updateInfo(@RequestBody @Valid UserUpdateDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        userService.updateInfo(userId, dto);
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> updatePassword(@RequestBody @Valid UserPasswordDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        userService.updatePassword(userId, dto);
        return Result.success();
    }

    @PutMapping("/ai-shortcut")
    public Result<Void> updateAiShortcut(@RequestBody @Valid AiShortcutDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        userService.updateAiShortcut(userId, dto);
        return Result.success();
    }

    @PostMapping(value = {"/avatar", "/avatar/"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(userService.uploadAvatar(userId, file));
    }
}

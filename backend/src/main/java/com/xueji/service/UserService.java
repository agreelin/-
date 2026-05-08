package com.xueji.service;

import com.xueji.dto.user.AiShortcutDTO;
import com.xueji.dto.user.UserPasswordDTO;
import com.xueji.dto.user.UserUpdateDTO;
import com.xueji.vo.user.UserVO;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

    UserVO getCurrentUserInfo(Long userId);

    void updateInfo(Long userId, UserUpdateDTO dto);

    void updatePassword(Long userId, UserPasswordDTO dto);

    void updateAiShortcut(Long userId, AiShortcutDTO dto);

    String uploadAvatar(Long userId, MultipartFile file);
}

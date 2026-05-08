package com.xueji.service.impl;

import com.xueji.dto.user.AiShortcutDTO;
import com.xueji.dto.user.UserPasswordDTO;
import com.xueji.dto.user.UserUpdateDTO;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.UserService;
import com.xueji.vo.user.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.upload-dir:./tmp/uploads}")
    private String uploadDir;

    @Override
    public UserVO getCurrentUserInfo(Long userId) {
        SysUser user = getUserById(userId);
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public void updateInfo(Long userId, UserUpdateDTO dto) {
        SysUser user = getUserById(userId);
        user.setNickname(dto.getNickname());
        user.setEmail(dto.getEmail());
        user.setAvatar(dto.getAvatar());
        sysUserMapper.updateById(user);
    }

    @Override
    public void updatePassword(Long userId, UserPasswordDTO dto) {
        SysUser user = getUserById(userId);
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "旧密码错误");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    @Override
    public void updateAiShortcut(Long userId, AiShortcutDTO dto) {
        SysUser user = getUserById(userId);
        user.setAiShortcut(dto.getAiShortcut());
        sysUserMapper.updateById(user);
    }

    @Override
    public String uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请上传头像文件");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(400, "仅支持图片格式文件");
        }

        String suffix = getSuffix(file.getOriginalFilename());
        if (suffix.isBlank()) {
            suffix = ".png";
        }

        String fileName = "u" + userId + "_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().replace("-", "") + suffix;
        Path targetDir = Path.of(uploadDir, "avatars").toAbsolutePath().normalize();
        Path targetPath = targetDir.resolve(fileName).normalize();

        try {
            Files.createDirectories(targetDir);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException(500, "头像上传失败");
        }

        String avatarUrl = "/uploads/avatars/" + fileName;
        SysUser user = getUserById(userId);
        user.setAvatar(avatarUrl);
        sysUserMapper.updateById(user);
        return avatarUrl;
    }

    private String getSuffix(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        String suffix = fileName.substring(fileName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (suffix.length() > 10) {
            return "";
        }
        return suffix;
    }

    private SysUser getUserById(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!user.getId().equals(userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        return user;
    }
}

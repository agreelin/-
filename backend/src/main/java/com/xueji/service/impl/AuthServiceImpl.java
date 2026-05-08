package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.dto.user.UserLoginDTO;
import com.xueji.dto.user.UserRegisterDTO;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.AuthService;
import com.xueji.service.EmailCodeService;
import com.xueji.service.LoginLogService;
import com.xueji.service.OperationLogService;
import com.xueji.utils.JwtUtils;
import com.xueji.vo.user.LoginVO;
import com.xueji.vo.user.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final LoginLogService loginLogService;
    private final OperationLogService operationLogService;
    private final EmailCodeService emailCodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(UserRegisterDTO dto) {
        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim().toLowerCase();
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .last("limit 1");
        SysUser existingUser = sysUserMapper.selectOne(queryWrapper);
        if (existingUser != null) {
            throw new BusinessException("用户名已被占用");
        }

        LambdaQueryWrapper<SysUser> emailQueryWrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, email)
                .last("limit 1");
        SysUser existingEmailUser = sysUserMapper.selectOne(emailQueryWrapper);
        if (existingEmailUser != null) {
            throw new BusinessException("邮箱已被占用");
        }

        emailCodeService.verifyRegisterCode(email, dto.getEmailCode());

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname() == null || dto.getNickname().isBlank() ? username : dto.getNickname().trim());
        user.setAiShortcut("Ctrl+Space");
        user.setStatus(1);
        user.setRole("USER");
        sysUserMapper.insert(user);

        operationLogService.saveLog(user.getId(), "USER", "REGISTER", "用户注册成功");
    }

    @Override
    public LoginVO login(UserLoginDTO dto) {
        String account = dto.getUsername().trim();
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<SysUser>()
                .and(wrapper -> wrapper.eq(SysUser::getUsername, account).or().eq(SysUser::getEmail, account.toLowerCase()))
                .last("limit 1");
        SysUser user = sysUserMapper.selectOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(400, "用户名或密码错误");
        }

        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(400, "用户名或密码错误");
        }

        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        String token = jwtUtils.generateToken(user.getId());
        loginLogService.recordLogin(user.getId());

        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setEmail(user.getEmail());
        userVO.setAvatar(user.getAvatar());
        userVO.setAiShortcut(user.getAiShortcut());

        LoginVO loginVO = new LoginVO();
        loginVO.setToken(token);
        loginVO.setUserInfo(userVO);
        return loginVO;
    }
}

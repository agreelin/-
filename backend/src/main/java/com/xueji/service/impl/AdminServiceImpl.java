package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xueji.common.PageResult;
import com.xueji.dto.admin.AdminLoginDTO;
import com.xueji.entity.AdminBackupRecord;
import com.xueji.entity.OperationLog;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.AdminBackupRecordMapper;
import com.xueji.mapper.OperationLogMapper;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.AdminService;
import com.xueji.service.OperationLogService;
import com.xueji.utils.JwtUtils;
import com.xueji.vo.admin.AdminBackupRecordVO;
import com.xueji.vo.admin.AdminOperationLogVO;
import com.xueji.vo.admin.AdminOverviewVO;
import com.xueji.vo.admin.AdminUserVO;
import com.xueji.vo.user.LoginVO;
import com.xueji.vo.user.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final Path BACKUP_DIR = Path.of("./tmp/admin-backups");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SysUserMapper sysUserMapper;
    private final OperationLogMapper operationLogMapper;
    private final AdminBackupRecordMapper adminBackupRecordMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final OperationLogService operationLogService;

    @Override
    public LoginVO login(AdminLoginDTO dto) {
        String account = dto.getUsername().trim();
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .and(wrapper -> wrapper.eq(SysUser::getUsername, account).or().eq(SysUser::getEmail, account.toLowerCase()))
                .eq(SysUser::getRole, "ADMIN")
                .last("limit 1"));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(400, "管理员账号或密码错误");
        }
        if (!Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(403, "管理员账号已禁用");
        }

        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setEmail(user.getEmail());
        userVO.setAvatar(user.getAvatar());
        userVO.setAiShortcut(user.getAiShortcut());

        LoginVO loginVO = new LoginVO();
        loginVO.setToken(jwtUtils.generateToken(user.getId(), "ADMIN"));
        loginVO.setUserInfo(userVO);
        operationLogService.saveLog(user.getId(), "ADMIN", "LOGIN", "管理员登录");
        return loginVO;
    }

    @Override
    public AdminOverviewVO overview() {
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        AdminOverviewVO vo = new AdminOverviewVO();
        vo.setTotalUsers(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "USER")));
        vo.setEnabledUsers(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "USER").eq(SysUser::getStatus, 1)));
        vo.setDisabledUsers(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "USER").eq(SysUser::getStatus, 0)));
        vo.setTodayRegisteredUsers(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "USER").ge(SysUser::getCreateTime, todayStart)));
        vo.setTotalOperationLogs(operationLogMapper.selectCount(null));
        vo.setTodayOperationLogs(operationLogMapper.selectCount(new LambdaQueryWrapper<OperationLog>().ge(OperationLog::getCreateTime, todayStart)));
        return vo;
    }

    @Override
    public PageResult<AdminUserVO> users(String keyword, Integer status, Integer pageNum, Integer pageSize) {
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        Page<SysUser> page = new Page<>(safePageNum, safePageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "USER")
                .orderByDesc(SysUser::getCreateTime);
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.trim();
            wrapper.and(item -> item.like(SysUser::getUsername, value).or().like(SysUser::getEmail, value).or().like(SysUser::getNickname, value));
        }
        Page<SysUser> result = sysUserMapper.selectPage(page, wrapper);
        List<AdminUserVO> records = result.getRecords().stream().map(this::toUserVO).toList();
        return toPageResult(result, records);
    }

    @Override
    public void updateUserStatus(Long userId, Integer status, Long adminUserId) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "用户状态不合法");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !"USER".equals(user.getRole())) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
        operationLogService.saveLog(adminUserId, "ADMIN_USER", "UPDATE_STATUS", "更新用户状态: " + userId + " -> " + status);
    }

    @Override
    public PageResult<AdminOperationLogVO> operationLogs(String keyword, String module, String operation, Integer pageNum, Integer pageSize) {
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        Page<OperationLog> page = new Page<>(safePageNum, safePageSize);
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>().orderByDesc(OperationLog::getCreateTime);
        if (module != null && !module.isBlank()) {
            wrapper.eq(OperationLog::getModule, module.trim());
        }
        if (operation != null && !operation.isBlank()) {
            wrapper.eq(OperationLog::getOperation, operation.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.trim();
            wrapper.and(item -> item.like(OperationLog::getDetail, value).or().like(OperationLog::getModule, value).or().like(OperationLog::getOperation, value));
        }
        Page<OperationLog> result = operationLogMapper.selectPage(page, wrapper);
        Map<Long, SysUser> userMap = loadUserMap(result.getRecords());
        List<AdminOperationLogVO> records = result.getRecords().stream().map(item -> toLogVO(item, userMap.get(item.getUserId()))).toList();
        return toPageResult(result, records);
    }

    @Override
    public AdminBackupRecordVO backupOperationLogs(Long adminUserId) {
        try {
            Files.createDirectories(BACKUP_DIR);
            String fileName = "operation-logs-" + FILE_TIME.format(LocalDateTime.now()) + ".csv";
            Path filePath = BACKUP_DIR.resolve(fileName).toAbsolutePath().normalize();
            List<OperationLog> logs = operationLogMapper.selectList(new LambdaQueryWrapper<OperationLog>().orderByAsc(OperationLog::getCreateTime));
            Map<Long, SysUser> userMap = loadUserMap(logs);
            try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                writer.write("id,userId,username,email,module,operation,detail,ip,createTime");
                writer.newLine();
                for (OperationLog log : logs) {
                    SysUser user = userMap.get(log.getUserId());
                    writer.write(csv(log.getId()) + "," + csv(log.getUserId()) + "," + csv(user == null ? "" : user.getUsername()) + ","
                            + csv(user == null ? "" : user.getEmail()) + "," + csv(log.getModule()) + "," + csv(log.getOperation()) + ","
                            + csv(log.getDetail()) + "," + csv(log.getIp()) + "," + csv(log.getCreateTime()));
                    writer.newLine();
                }
            }

            AdminBackupRecord record = new AdminBackupRecord();
            record.setAdminUserId(adminUserId);
            record.setBackupType("OPERATION_LOG");
            record.setFileName(fileName);
            record.setFilePath(filePath.toString());
            record.setFileSize(Files.size(filePath));
            record.setStatus("SUCCESS");
            record.setCreateTime(LocalDateTime.now());
            adminBackupRecordMapper.insert(record);
            operationLogService.saveLog(adminUserId, "ADMIN_BACKUP", "EXPORT", "备份所有用户操作日志: " + fileName);
            return toBackupVO(record);
        } catch (IOException exception) {
            throw new BusinessException(500, "操作日志备份失败");
        }
    }

    @Override
    public List<AdminBackupRecordVO> backupRecords() {
        return adminBackupRecordMapper.selectList(new LambdaQueryWrapper<AdminBackupRecord>().orderByDesc(AdminBackupRecord::getCreateTime))
                .stream().map(this::toBackupVO).toList();
    }

    @Override
    public Path resolveBackupPath(Long backupId) {
        AdminBackupRecord record = adminBackupRecordMapper.selectById(backupId);
        if (record == null || record.getFilePath() == null) {
            throw new BusinessException(404, "备份文件不存在");
        }
        Path path = Path.of(record.getFilePath()).toAbsolutePath().normalize();
        if (!Files.exists(path)) {
            throw new BusinessException(404, "备份文件不存在");
        }
        return path;
    }

    private AdminUserVO toUserVO(SysUser user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setOperationLogCount(operationLogMapper.selectCount(new LambdaQueryWrapper<OperationLog>().eq(OperationLog::getUserId, user.getId())));
        return vo;
    }

    private AdminOperationLogVO toLogVO(OperationLog log, SysUser user) {
        AdminOperationLogVO vo = new AdminOperationLogVO();
        vo.setId(log.getId());
        vo.setUserId(log.getUserId());
        vo.setUsername(user == null ? null : user.getUsername());
        vo.setEmail(user == null ? null : user.getEmail());
        vo.setModule(log.getModule());
        vo.setOperation(log.getOperation());
        vo.setDetail(log.getDetail());
        vo.setIp(log.getIp());
        vo.setCreateTime(log.getCreateTime());
        return vo;
    }

    private AdminBackupRecordVO toBackupVO(AdminBackupRecord record) {
        AdminBackupRecordVO vo = new AdminBackupRecordVO();
        vo.setId(record.getId());
        vo.setAdminUserId(record.getAdminUserId());
        vo.setBackupType(record.getBackupType());
        vo.setFileName(record.getFileName());
        vo.setFilePath(record.getFilePath());
        vo.setFileSize(record.getFileSize());
        vo.setStatus(record.getStatus());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private Map<Long, SysUser> loadUserMap(List<OperationLog> logs) {
        Set<Long> ids = logs.stream().map(OperationLog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    private <S, T> PageResult<T> toPageResult(Page<S> page, List<T> records) {
        PageResult<T> result = new PageResult<>();
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        result.setCurrent(page.getCurrent());
        result.setRecords(records);
        return result;
    }

    private String csv(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}

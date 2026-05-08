package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xueji.dto.ai.AiProviderConfigAddDTO;
import com.xueji.dto.ai.AiProviderConfigUpdateDTO;
import com.xueji.entity.AiProviderConfig;
import com.xueji.entity.AiProviderTemplate;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.AiProviderConfigMapper;
import com.xueji.mapper.AiProviderTemplateMapper;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.AiProviderService;
import com.xueji.vo.ai.AiProviderConfigVO;
import com.xueji.vo.ai.AiProviderTemplateVO;
import com.xueji.vo.ai.TestResultVO;
import lombok.RequiredArgsConstructor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AiProviderServiceImpl implements AiProviderService {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final AiProviderTemplateMapper aiProviderTemplateMapper;
    private final AiProviderConfigMapper aiProviderConfigMapper;
    private final SysUserMapper sysUserMapper;
    private final OkHttpClient okHttpClient;
    private final ObjectMapper objectMapper;

    @Override
    public List<AiProviderTemplateVO> getTemplates() {
        List<AiProviderTemplate> templates = aiProviderTemplateMapper.selectList(
                new LambdaQueryWrapper<AiProviderTemplate>()
                        .eq(AiProviderTemplate::getIsActive, 1)
                        .orderByAsc(AiProviderTemplate::getSortOrder)
        );
        return templates.stream().map(template -> {
            AiProviderTemplateVO vo = new AiProviderTemplateVO();
            BeanUtils.copyProperties(template, vo);
            return vo;
        }).toList();
    }

    @Override
    public List<AiProviderConfigVO> getUserConfigs(Long userId) {
        List<AiProviderConfig> configs = aiProviderConfigMapper.selectList(
                new LambdaQueryWrapper<AiProviderConfig>()
                        .eq(AiProviderConfig::getUserId, userId)
                        .orderByDesc(AiProviderConfig::getIsDefault)
                        .orderByDesc(AiProviderConfig::getCreateTime)
        );

        List<AiProviderTemplate> templates = aiProviderTemplateMapper.selectList(new LambdaQueryWrapper<>());
        Map<Long, AiProviderTemplate> templateMap = new HashMap<>();
        for (AiProviderTemplate template : templates) {
            templateMap.put(template.getId(), template);
        }

        return configs.stream().map(config -> {
            AiProviderConfigVO vo = new AiProviderConfigVO();
            BeanUtils.copyProperties(config, vo);
            vo.setApiKey(maskApiKey(config.getApiKey()));

            if (config.getTemplateId() != null) {
                AiProviderTemplate template = templateMap.get(config.getTemplateId());
                if (template != null) {
                    vo.setTemplateName(template.getName());
                    vo.setTemplateLogoUrl(template.getLogoUrl());
                }
            }
            return vo;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addConfig(Long userId, AiProviderConfigAddDTO dto) {
        if (dto.getTemplateId() != null) {
            AiProviderTemplate template = aiProviderTemplateMapper.selectById(dto.getTemplateId());
            if (template == null || !Objects.equals(template.getIsActive(), 1)) {
                throw new BusinessException(400, "模板不存在或已禁用");
            }
        }

        long count = aiProviderConfigMapper.selectCount(
                new LambdaQueryWrapper<AiProviderConfig>().eq(AiProviderConfig::getUserId, userId)
        );
        boolean setAsDefault = count == 0;

        AiProviderConfig config = new AiProviderConfig();
        config.setUserId(userId);
        config.setTemplateId(dto.getTemplateId());
        config.setAlias(dto.getAlias());
        config.setBaseUrl(trimBaseUrl(dto.getBaseUrl()));
        config.setApiKey(dto.getApiKey());
        config.setModel(dto.getModel());
        config.setIsDefault(setAsDefault ? 1 : null);
        aiProviderConfigMapper.insert(config);

        if (setAsDefault) {
            SysUser user = requireUser(userId);
            user.setActiveProviderId(config.getId());
            sysUserMapper.updateById(user);
        }
        return config.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConfig(Long userId, Long configId, AiProviderConfigUpdateDTO dto) {
        AiProviderConfig config = requireOwnedConfig(userId, configId);
        config.setAlias(dto.getAlias());
        config.setBaseUrl(trimBaseUrl(dto.getBaseUrl()));
        config.setModel(dto.getModel());
        if (dto.getApiKey() != null && !dto.getApiKey().isBlank()) {
            config.setApiKey(dto.getApiKey());
        }
        aiProviderConfigMapper.updateById(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConfig(Long userId, Long configId) {
        AiProviderConfig config = requireOwnedConfig(userId, configId);
        aiProviderConfigMapper.deleteById(configId);

        SysUser user = requireUser(userId);
        if (!Objects.equals(config.getIsDefault(), 1)) {
            if (Objects.equals(user.getActiveProviderId(), configId)) {
                user.setActiveProviderId(null);
                sysUserMapper.updateById(user);
            }
            return;
        }

        List<AiProviderConfig> remainConfigs = aiProviderConfigMapper.selectList(
                new LambdaQueryWrapper<AiProviderConfig>()
                        .eq(AiProviderConfig::getUserId, userId)
                        .orderByAsc(AiProviderConfig::getId)
        );

        if (remainConfigs.isEmpty()) {
            user.setActiveProviderId(null);
            sysUserMapper.updateById(user);
            return;
        }

        AiProviderConfig newDefault = remainConfigs.get(0);
        aiProviderConfigMapper.update(
                null,
                new LambdaUpdateWrapper<AiProviderConfig>()
                        .eq(AiProviderConfig::getUserId, userId)
                        .set(AiProviderConfig::getIsDefault, null)
        );
        aiProviderConfigMapper.update(
                null,
                new LambdaUpdateWrapper<AiProviderConfig>()
                        .eq(AiProviderConfig::getId, newDefault.getId())
                        .set(AiProviderConfig::getIsDefault, 1)
        );

        user.setActiveProviderId(newDefault.getId());
        sysUserMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultConfig(Long userId, Long configId) {
        requireOwnedConfig(userId, configId);
        aiProviderConfigMapper.update(
                null,
                new LambdaUpdateWrapper<AiProviderConfig>()
                        .eq(AiProviderConfig::getUserId, userId)
                        .set(AiProviderConfig::getIsDefault, null)
        );
        aiProviderConfigMapper.update(
                null,
                new LambdaUpdateWrapper<AiProviderConfig>()
                        .eq(AiProviderConfig::getId, configId)
                        .set(AiProviderConfig::getIsDefault, 1)
        );

        SysUser user = requireUser(userId);
        user.setActiveProviderId(configId);
        sysUserMapper.updateById(user);
    }

    @Override
    public TestResultVO testConnection(Long userId, Long configId) {
        AiProviderConfig config = requireOwnedConfig(userId, configId);
        String requestUrl = trimBaseUrl(config.getBaseUrl()) + "/chat/completions";

        String jsonBody;
        try {
            Map<String, Object> requestMap = new HashMap<>();
            requestMap.put("model", config.getModel());
            requestMap.put("max_tokens", 5);
            requestMap.put("messages", List.of(Map.of("role", "user", "content", "hi")));
            jsonBody = objectMapper.writeValueAsString(requestMap);
        } catch (Exception exception) {
            throw new BusinessException(500, "构建测试请求失败");
        }

        Request request = new Request.Builder()
                .url(requestUrl)
                .addHeader("Authorization", "Bearer " + config.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(jsonBody, JSON))
                .build();

        OkHttpClient shortClient = okHttpClient.newBuilder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(5, TimeUnit.SECONDS)
                .build();

        long start = System.currentTimeMillis();
        TestResultVO result = new TestResultVO();
        try (Response response = shortClient.newCall(request).execute()) {
            long latency = System.currentTimeMillis() - start;
            result.setLatencyMs(latency);
            if (response.isSuccessful()) {
                result.setSuccess(true);
                return result;
            }
            result.setSuccess(false);
            result.setErrorMessage("HTTP " + response.code());
            return result;
        } catch (Exception exception) {
            long latency = System.currentTimeMillis() - start;
            result.setLatencyMs(latency);
            result.setSuccess(false);
            result.setErrorMessage(exception.getMessage());
            return result;
        }
    }

    private AiProviderConfig requireOwnedConfig(Long userId, Long configId) {
        AiProviderConfig config = aiProviderConfigMapper.selectById(configId);
        if (config == null) {
            throw new BusinessException(404, "配置不存在");
        }
        if (!Objects.equals(config.getUserId(), userId)) {
            throw new BusinessException(403, "无权操作此资源");
        }
        return config;
    }

    private SysUser requireUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private String trimBaseUrl(String baseUrl) {
        if (baseUrl == null) {
            return null;
        }
        String result = baseUrl.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "";
        }
        if (apiKey.length() <= 8) {
            return "****";
        }
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }
}

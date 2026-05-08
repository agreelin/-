package com.xueji.service;

import com.xueji.dto.ai.AiProviderConfigAddDTO;
import com.xueji.dto.ai.AiProviderConfigUpdateDTO;
import com.xueji.vo.ai.AiProviderConfigVO;
import com.xueji.vo.ai.AiProviderTemplateVO;
import com.xueji.vo.ai.TestResultVO;

import java.util.List;

public interface AiProviderService {

    List<AiProviderTemplateVO> getTemplates();

    List<AiProviderConfigVO> getUserConfigs(Long userId);

    Long addConfig(Long userId, AiProviderConfigAddDTO dto);

    void updateConfig(Long userId, Long configId, AiProviderConfigUpdateDTO dto);

    void deleteConfig(Long userId, Long configId);

    void setDefaultConfig(Long userId, Long configId);

    TestResultVO testConnection(Long userId, Long configId);
}

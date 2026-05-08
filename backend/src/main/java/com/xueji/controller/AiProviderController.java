package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.ai.AiProviderConfigAddDTO;
import com.xueji.dto.ai.AiProviderConfigUpdateDTO;
import com.xueji.service.AiProviderService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.ai.AiProviderConfigVO;
import com.xueji.vo.ai.AiProviderTemplateVO;
import com.xueji.vo.ai.TestResultVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai/providers")
@RequiredArgsConstructor
public class AiProviderController {

    private final AiProviderService aiProviderService;

    @GetMapping("/templates")
    public Result<List<AiProviderTemplateVO>> templates() {
        return Result.success(aiProviderService.getTemplates());
    }

    @GetMapping("/configs")
    public Result<List<AiProviderConfigVO>> configs() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(aiProviderService.getUserConfigs(userId));
    }

    @PostMapping("/configs")
    public Result<Long> addConfig(@RequestBody @Valid AiProviderConfigAddDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(aiProviderService.addConfig(userId, dto));
    }

    @PutMapping("/configs/{id}")
    public Result<Void> updateConfig(@PathVariable("id") Long id, @RequestBody @Valid AiProviderConfigUpdateDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiProviderService.updateConfig(userId, id, dto);
        return Result.success();
    }

    @DeleteMapping("/configs/{id}")
    public Result<Void> deleteConfig(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiProviderService.deleteConfig(userId, id);
        return Result.success();
    }

    @PutMapping("/configs/{id}/default")
    public Result<Void> setDefault(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiProviderService.setDefaultConfig(userId, id);
        return Result.success();
    }

    @PostMapping("/configs/{id}/test")
    public Result<TestResultVO> test(@PathVariable("id") Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(aiProviderService.testConnection(userId, id));
    }
}

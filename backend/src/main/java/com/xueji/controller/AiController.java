package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.ai.AiChatDTO;
import com.xueji.dto.ai.AiCompletionDTO;
import com.xueji.dto.ai.AiExpandDTO;
import com.xueji.dto.ai.AiPolishDTO;
import com.xueji.dto.ai.AiSummaryDTO;
import com.xueji.entity.AiChatRecord;
import com.xueji.service.AiService;
import com.xueji.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping("/chat")
    public void chat(@RequestBody @Valid AiChatDTO dto, HttpServletResponse response) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiService.chat(userId, dto, response);
    }

    @PostMapping("/summarize/{noteId}")
    public Result<String> summarize(@PathVariable("noteId") Long noteId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(aiService.summarize(userId, noteId));
    }

    @PostMapping("/summarize")
    public Result<String> summarize(@RequestBody AiSummaryDTO dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(aiService.summarize(userId, dto));
    }

    @PostMapping("/continue")
    public void continueWriting(@RequestBody AiCompletionDTO dto, HttpServletResponse response) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiService.continueWriting(userId, dto, response);
    }

    @PostMapping("/polish")
    public void polish(@RequestBody @Valid AiPolishDTO dto, HttpServletResponse response) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiService.polish(userId, dto, response);
    }

    @PostMapping("/expand")
    public void expand(@RequestBody @Valid AiExpandDTO dto, HttpServletResponse response) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiService.expand(userId, dto, response);
    }

    @GetMapping("/history/{sessionId}")
    public Result<List<AiChatRecord>> history(@PathVariable("sessionId") String sessionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(aiService.history(userId, sessionId));
    }

    @DeleteMapping("/history/{sessionId}")
    public Result<Void> clearHistory(@PathVariable("sessionId") String sessionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        aiService.clearHistory(userId, sessionId);
        return Result.success();
    }
}

package com.xueji.service;

import com.xueji.dto.ai.AiChatDTO;
import com.xueji.dto.ai.AiCompletionDTO;
import com.xueji.dto.ai.AiExpandDTO;
import com.xueji.dto.ai.AiPolishDTO;
import com.xueji.dto.ai.AiSummaryDTO;
import com.xueji.entity.AiChatRecord;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

public interface AiService {

    void chat(Long userId, AiChatDTO dto, HttpServletResponse response);

    String summarize(Long userId, Long noteId);

    String summarize(Long userId, AiSummaryDTO dto);

    void continueWriting(Long userId, AiCompletionDTO dto, HttpServletResponse response);

    void polish(Long userId, AiPolishDTO dto, HttpServletResponse response);

    void expand(Long userId, AiExpandDTO dto, HttpServletResponse response);

    List<AiChatRecord> history(Long userId, String sessionId);

    void clearHistory(Long userId, String sessionId);
}

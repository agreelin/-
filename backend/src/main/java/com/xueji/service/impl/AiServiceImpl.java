package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xueji.dto.ai.AiChatDTO;
import com.xueji.dto.ai.AiChatMessageDTO;
import com.xueji.dto.ai.AiCompletionDTO;
import com.xueji.dto.ai.AiExpandDTO;
import com.xueji.dto.ai.AiPolishDTO;
import com.xueji.dto.ai.AiSummaryDTO;
import com.xueji.entity.AiChatRecord;
import com.xueji.entity.AiProviderConfig;
import com.xueji.entity.NoteInfo;
import com.xueji.entity.SysUser;
import com.xueji.exception.BusinessException;
import com.xueji.mapper.AiChatRecordMapper;
import com.xueji.mapper.AiProviderConfigMapper;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.mapper.SysUserMapper;
import com.xueji.service.NoteContentRepositoryService;
import com.xueji.service.AiService;
import com.xueji.utils.MarkdownUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private static final String CONTINUE_RULE_PROMPT = "你是笔记续写助手。严格遵守："
            + "1) 仅输出续写内容，不要重复原文；"
            + "2) 保持与原文一致的人称、语气和术语；"
            + "3) 事实不确定时明确标注“待确认”；"
            + "4) 输出长度控制在120~260字。";

    private static final String POLISH_RULE_PROMPT = "你是文本润色助手。严格遵守："
            + "1) 不改变原意、不新增事实；"
            + "2) 优先修复语病与结构，提升清晰度；"
            + "3) 保留专有名词、链接和代码片段；"
            + "4) 直接输出润色后的结果。";

    private static final String EXPAND_RULE_PROMPT = "你是内容扩展助手。严格遵守："
            + "1) 围绕原文主题扩展，不偏题；"
            + "2) 采用“要点+简短示例”结构；"
            + "3) 不编造来源，未知信息标注“待补充”；"
            + "4) 输出长度控制在200~400字。";

    private static final String SUMMARY_RULE_PROMPT = "你是摘要助手。严格遵守："
            + "1) 提炼核心观点与结论；"
            + "2) 不抄整句、不加入外部信息；"
            + "3) 优先输出3条要点；"
            + "4) 最后补一行“TL;DR：...”。";

    private final SysUserMapper sysUserMapper;
    private final AiProviderConfigMapper aiProviderConfigMapper;
    private final AiChatRecordMapper aiChatRecordMapper;
    private final NoteInfoMapper noteInfoMapper;
    private final NoteContentRepositoryService noteContentRepositoryService;
    private final OkHttpClient okHttpClient;
    private final ObjectMapper objectMapper;

    @Value("${ai.system-prompt:你是「学迹知识库AI写作助手」，请使用简洁专业的中文回答，必要时使用Markdown格式。}")
    private String systemPrompt;

    @Override
    public void chat(Long userId, AiChatDTO dto, HttpServletResponse response) {
        AiProviderConfig config = getActiveConfig(userId, "请先在「设置 -> AI配置」中添加AI提供商配置");

        String sessionId = dto.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString().replace("-", "");
        }

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        String contextText = resolveTargetText(userId, dto.getNoteId(), dto.getSelectedText(), dto.getFullText());
        if (!contextText.isBlank()) {
            String scope = dto.getSelectedText() != null && !dto.getSelectedText().isBlank() ? "选中内容" : "整篇笔记";
            messages.add(Map.of("role", "user", "content", "以下是当前笔记" + scope + "，仅作为对话上下文参考：\n" + contextText));
        }
        if (dto.getHistory() != null) {
            for (AiChatMessageDTO item : dto.getHistory()) {
                if (item.getRole() == null || item.getRole().isBlank() || item.getContent() == null || item.getContent().isBlank()) {
                    continue;
                }
                messages.add(Map.of("role", item.getRole(), "content", item.getContent()));
            }
        }
        messages.add(Map.of("role", "user", "content", dto.getMessage()));

        String assistantText = streamChatCompletion(config, messages, true, response);
        saveChatRecord(userId, dto.getNoteId(), sessionId, "user", dto.getMessage());
        if (assistantText != null && !assistantText.isBlank()) {
            saveChatRecord(userId, dto.getNoteId(), sessionId, "assistant", assistantText);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String summarize(Long userId, Long noteId) {
        AiSummaryDTO dto = new AiSummaryDTO();
        dto.setNoteId(noteId);
        return summarize(userId, dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String summarize(Long userId, AiSummaryDTO dto) {
        AiProviderConfig config = getActiveConfig(userId, "请先在「设置 -> AI配置」中添加AI提供商配置");
        String targetText = resolveTargetText(userId, dto.getNoteId(), dto.getSelectedText(), dto.getFullText());
        if (targetText.isBlank()) {
            throw new BusinessException(400, "请先提供需要摘要的文本内容");
        }
        String plainText = MarkdownUtils.extractPlainText(targetText);
        String instruction = safe(dto.getInstruction());

        String prompt = SUMMARY_RULE_PROMPT
                + "\n\n补充要求：" + (instruction.isBlank() ? "无" : instruction)
                + "\n\n待处理文本：\n" + plainText;

        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", prompt)
        );

        String summaryRulePrompt = "你是摘要助手。严格遵守："
                + "1) 提炼核心观点与结论；"
                + "2) 不抄整句，不加入外部信息；"
                + "3) 优先输出3条要点；"
                + "4) 最后补一行“TL;DR：...”。";
        String summarySystemPrompt = "你是「学迹知识库AI写作助手」，请使用简洁专业的中文回答，必要时使用Markdown格式。";
        prompt = summaryRulePrompt
                + "\n\n补充要求：" + (instruction.isBlank() ? "无" : instruction)
                + "\n\n待处理文本：\n" + plainText;
        messages = List.of(
                Map.of("role", "system", "content", summarySystemPrompt),
                Map.of("role", "user", "content", prompt)
        );

        String summary = requestNonStream(config, messages);
        if (dto.getNoteId() != null && (dto.getSelectedText() == null || dto.getSelectedText().isBlank())) {
            NoteInfo note = noteInfoMapper.selectById(dto.getNoteId());
            if (note != null && Objects.equals(note.getUserId(), userId)) {
                note.setSummary(summary);
                noteInfoMapper.updateById(note);
            }
        }
        return summary;
    }

    @Override
    public void continueWriting(Long userId, AiCompletionDTO dto, HttpServletResponse response) {
        AiProviderConfig config = getActiveConfig(userId, "请先在「设置 -> AI配置」中添加AI提供商配置");
        String targetText = resolveTargetText(userId, dto.getNoteId(), dto.getSelectedText(), dto.getFullText());
        if (targetText.isBlank()) {
            throw new BusinessException(400, "请先提供续写基准文本");
        }
        String instruction = safe(dto.getInstruction());

        String prompt = CONTINUE_RULE_PROMPT
                + "\n\n补充要求：" + (instruction.isBlank() ? "无" : instruction)
                + "\n\n待续写文本：\n" + targetText;

        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", prompt)
        );
        streamChatCompletion(config, messages, true, response);
    }

    @Override
    public void polish(Long userId, AiPolishDTO dto, HttpServletResponse response) {
        AiProviderConfig config = getActiveConfig(userId, "请先在「设置 -> AI配置」中添加AI提供商配置");
        String targetText = resolveTargetText(userId, dto.getNoteId(), dto.getSelectedText(), dto.getFullText());
        if (targetText.isBlank()) {
            throw new BusinessException(400, "请先提供需要润色的文本");
        }
        String style = dto.getStyle() == null || dto.getStyle().isBlank() ? "formal" : dto.getStyle();
        String instruction = safe(dto.getInstruction());

        String prompt = POLISH_RULE_PROMPT
                + "\n\n风格偏好：" + style
                + "\n补充要求：" + (instruction.isBlank() ? "无" : instruction)
                + "\n\n待润色文本：\n" + targetText;

        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", prompt)
        );
        streamChatCompletion(config, messages, true, response);
    }

    @Override
    public void expand(Long userId, AiExpandDTO dto, HttpServletResponse response) {
        AiProviderConfig config = getActiveConfig(userId, "请先在「设置 -> AI配置」中添加AI提供商配置");
        String targetText = resolveTargetText(userId, dto.getNoteId(), dto.getSelectedText(), dto.getFullText());
        if (targetText.isBlank()) {
            throw new BusinessException(400, "请先提供需要扩展的文本");
        }
        String instruction = safe(dto.getInstruction());

        String prompt = EXPAND_RULE_PROMPT
                + "\n\n补充要求：" + (instruction.isBlank() ? "无" : instruction)
                + "\n\n待扩展文本：\n" + targetText;

        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", prompt)
        );
        streamChatCompletion(config, messages, true, response);
    }

    @Override
    public List<AiChatRecord> history(Long userId, String sessionId) {
        return aiChatRecordMapper.selectList(
                new LambdaQueryWrapper<AiChatRecord>()
                        .eq(AiChatRecord::getUserId, userId)
                        .eq(AiChatRecord::getSessionId, sessionId)
                        .orderByAsc(AiChatRecord::getId)
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearHistory(Long userId, String sessionId) {
        aiChatRecordMapper.delete(
                new LambdaQueryWrapper<AiChatRecord>()
                        .eq(AiChatRecord::getUserId, userId)
                        .eq(AiChatRecord::getSessionId, sessionId)
        );
    }

    private String resolveTargetText(Long userId, Long noteId, String selectedText, String fullText) {
        if (selectedText != null && !selectedText.isBlank()) {
            return selectedText.trim();
        }
        if (fullText != null && !fullText.isBlank()) {
            return fullText.trim();
        }
        if (noteId == null) {
            return "";
        }
        NoteInfo note = noteInfoMapper.selectById(noteId);
        if (note == null || !Objects.equals(note.getUserId(), userId)) {
            return "";
        }
        return noteContentRepositoryService.readContent(note.getContent()).trim();
    }

    private AiProviderConfig getActiveConfig(Long userId, String missingMessage) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (user.getActiveProviderId() == null) {
            throw new BusinessException(400, missingMessage);
        }
        AiProviderConfig config = aiProviderConfigMapper.selectById(user.getActiveProviderId());
        if (config == null || !Objects.equals(config.getUserId(), userId)) {
            throw new BusinessException(400, "当前默认AI配置不存在，请重新设置");
        }
        return config;
    }

    private String streamChatCompletion(AiProviderConfig config,
                                        List<Map<String, String>> messages,
                                        boolean stream,
                                        HttpServletResponse response) {
        String url = trimBaseUrl(config.getBaseUrl()) + "/chat/completions";

        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", config.getModel());
            body.put("stream", stream);
            body.put("messages", messages);

            String requestBody = objectMapper.writeValueAsString(body);
            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + config.getApiKey())
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody, JSON))
                    .build();

            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType("text/event-stream;charset=UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");

            try (Response aiResponse = okHttpClient.newCall(request).execute()) {
                if (!aiResponse.isSuccessful()) {
                    String error = aiResponse.body() == null ? "" : aiResponse.body().string();
                    throw new BusinessException(500, "AI请求失败: HTTP " + aiResponse.code() + " " + error);
                }

                ResponseBody responseBody = aiResponse.body();
                if (responseBody == null) {
                    throw new BusinessException(500, "AI响应为空");
                }

                StringBuilder assistantBuilder = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(responseBody.byteStream(), StandardCharsets.UTF_8));
                     PrintWriter writer = response.getWriter()) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) {
                            continue;
                        }

                        String payload = line.substring(5).trim();
                        if ("[DONE]".equals(payload)) {
                            writer.write("data: [DONE]\n\n");
                            writer.flush();
                            break;
                        }

                        String deltaText = extractDeltaText(payload);
                        if (deltaText != null && !deltaText.isBlank()) {
                            assistantBuilder.append(deltaText);
                        }

                        writer.write("data: " + payload + "\n\n");
                        writer.flush();
                    }
                }
                return assistantBuilder.toString();
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            log.error("AI流式请求失败", exception);
            throw new BusinessException(500, "AI请求失败: " + exception.getMessage());
        }
    }

    private String requestNonStream(AiProviderConfig config, List<Map<String, String>> messages) {
        String url = trimBaseUrl(config.getBaseUrl()) + "/chat/completions";
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", config.getModel());
            body.put("stream", false);
            body.put("messages", messages);

            String requestBody = objectMapper.writeValueAsString(body);
            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + config.getApiKey())
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody, JSON))
                    .build();

            try (Response response = okHttpClient.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    throw new BusinessException(500, "AI请求失败");
                }
                JsonNode root = objectMapper.readTree(response.body().string());
                JsonNode message = root.path("choices").path(0).path("message");
                String content = extractMessageText(message.path("content"));
                if (!content.isBlank()) {
                    return content;
                }
                String reasoningContent = extractMessageText(message.path("reasoning_content"));
                if (!reasoningContent.isBlank()) {
                    return reasoningContent;
                }
                String text = root.path("choices").path(0).path("text").asText("");
                return text == null ? "" : text;
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(500, "AI请求失败: " + exception.getMessage());
        }
    }

    private String extractDeltaText(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode delta = root.path("choices").path(0).path("delta").path("content");
            return delta.isMissingNode() ? "" : delta.asText();
        } catch (Exception exception) {
            return "";
        }
    }

    private String extractMessageText(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return "";
        }
        if (node.isTextual()) {
            return node.asText("");
        }
        if (node.isArray()) {
            StringBuilder builder = new StringBuilder();
            for (JsonNode item : node) {
                if (item == null || item.isNull()) {
                    continue;
                }
                if (item.isTextual()) {
                    builder.append(item.asText(""));
                    continue;
                }
                String type = item.path("type").asText("");
                if ("text".equals(type)) {
                    builder.append(item.path("text").asText(""));
                    continue;
                }
                JsonNode textNode = item.path("text");
                if (textNode.isTextual()) {
                    builder.append(textNode.asText(""));
                }
            }
            return builder.toString();
        }
        return node.asText("");
    }

    private void saveChatRecord(Long userId, Long noteId, String sessionId, String role, String content) {
        AiChatRecord record = new AiChatRecord();
        record.setUserId(userId);
        record.setNoteId(noteId);
        record.setSessionId(sessionId);
        record.setRole(role);
        record.setContent(content);
        record.setTokens(0);
        record.setCreateTime(LocalDateTime.now());
        aiChatRecordMapper.insert(record);
    }

    private String trimBaseUrl(String baseUrl) {
        String result = baseUrl == null ? "" : baseUrl.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }
}

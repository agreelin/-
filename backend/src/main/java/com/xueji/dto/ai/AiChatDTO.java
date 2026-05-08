package com.xueji.dto.ai;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class AiChatDTO {
    private String sessionId;
    private Long noteId;
    private String selectedText;
    private String fullText;

    @NotBlank(message = "message不能为空")
    private String message;

    private List<AiChatMessageDTO> history;
}

package com.xueji.dto.ai;

import lombok.Data;

@Data
public class AiCompletionDTO {
    private Long noteId;
    private String selectedText;
    private String fullText;
    private String instruction;
}

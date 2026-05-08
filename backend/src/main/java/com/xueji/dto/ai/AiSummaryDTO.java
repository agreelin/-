package com.xueji.dto.ai;

import lombok.Data;

@Data
public class AiSummaryDTO {

    private Long noteId;

    private String selectedText;

    private String fullText;

    private String instruction;
}

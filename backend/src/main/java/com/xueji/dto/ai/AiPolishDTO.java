package com.xueji.dto.ai;

import lombok.Data;

@Data
public class AiPolishDTO {

    private Long noteId;

    private String selectedText;

    private String fullText;

    private String style;

    private String instruction;
}

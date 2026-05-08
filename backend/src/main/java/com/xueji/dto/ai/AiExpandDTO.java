package com.xueji.dto.ai;

import lombok.Data;

@Data
public class AiExpandDTO {

    private Long noteId;

    private String selectedText;

    private String fullText;

    private String instruction;
}

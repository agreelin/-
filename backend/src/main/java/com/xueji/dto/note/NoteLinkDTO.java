package com.xueji.dto.note;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NoteLinkDTO {

    @NotNull(message = "源笔记不能为空")
    private Long sourceNoteId;

    @NotNull(message = "目标笔记不能为空")
    private Long targetNoteId;

    private String linkText;
}

package com.xueji.dto.ai;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiChatMessageDTO {

    @NotBlank(message = "role不能为空")
    private String role;

    @NotBlank(message = "content不能为空")
    private String content;
}

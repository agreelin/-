package com.xueji.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiShortcutDTO {

    @NotBlank(message = "快捷键不能为空")
    @Size(max = 30, message = "快捷键长度不能超过30")
    private String aiShortcut;
}

package com.xueji.dto.ai;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiProviderConfigUpdateDTO {
    private String alias;

    @NotBlank(message = "baseUrl不能为空")
    private String baseUrl;

    private String apiKey;

    @NotBlank(message = "model不能为空")
    private String model;
}

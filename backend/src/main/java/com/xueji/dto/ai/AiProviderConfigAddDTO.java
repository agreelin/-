package com.xueji.dto.ai;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiProviderConfigAddDTO {
    private Long templateId;
    private String alias;

    @NotBlank(message = "baseUrl不能为空")
    private String baseUrl;

    @NotBlank(message = "apiKey不能为空")
    private String apiKey;

    @NotBlank(message = "model不能为空")
    private String model;
}

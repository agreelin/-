package com.xueji.vo.ai;

import lombok.Data;

@Data
public class AiProviderConfigVO {
    private Long id;
    private Long templateId;
    private String templateName;
    private String templateLogoUrl;
    private String alias;
    private String baseUrl;
    private String apiKey;
    private String model;
    private Integer isDefault;
}

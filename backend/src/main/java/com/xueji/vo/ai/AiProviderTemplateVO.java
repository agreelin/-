package com.xueji.vo.ai;

import lombok.Data;

@Data
public class AiProviderTemplateVO {
    private Long id;
    private String name;
    private String slug;
    private String baseUrl;
    private String models;
    private String defaultModel;
    private String apiDocUrl;
    private String logoUrl;
}

package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_provider_template")
public class AiProviderTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String slug;
    private String baseUrl;
    private String models;
    private String defaultModel;
    private String authHeader;
    private String authPrefix;
    private String apiDocUrl;
    private String logoUrl;
    private Integer sortOrder;
    private Integer isActive;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

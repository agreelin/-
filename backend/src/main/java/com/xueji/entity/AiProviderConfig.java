package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.xueji.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_provider_config")
public class AiProviderConfig extends BaseEntity {
    private Long userId;
    private Long templateId;
    private String alias;
    private String baseUrl;
    private String apiKey;
    private String model;
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer isDefault;
}

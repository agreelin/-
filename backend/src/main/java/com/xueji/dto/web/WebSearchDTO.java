package com.xueji.dto.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WebSearchDTO {

    @NotBlank(message = "搜索关键词不能为空")
    private String keyword;

    private String engine;

    @Min(value = 1, message = "返回条数不能小于1")
    @Max(value = 50, message = "返回条数不能超过50")
    private Integer limit;
}

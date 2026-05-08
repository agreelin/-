package com.xueji.dto.tag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TagUpdateDTO {

    @NotBlank(message = "标签名不能为空")
    @Size(max = 30, message = "标签名长度不能超过30")
    private String name;

    @Size(max = 20, message = "颜色值长度不能超过20")
    private String color;
}

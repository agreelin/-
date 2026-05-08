package com.xueji.dto.category;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CategoryAddDTO {
    private Long parentId;

    @NotBlank(message = "分类名不能为空")
    private String name;

    private String icon;
    private Integer sortOrder;
}

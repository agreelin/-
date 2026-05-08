package com.xueji.dto.category;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CategorySortDTO {
    @NotNull(message = "分类ID不能为空")
    private Long id;

    @NotNull(message = "排序值不能为空")
    private Integer sortOrder;
}

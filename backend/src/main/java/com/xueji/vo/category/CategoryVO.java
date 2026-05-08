package com.xueji.vo.category;

import lombok.Data;

@Data
public class CategoryVO {
    private Long id;
    private Long parentId;
    private String name;
    private String icon;
    private Integer sortOrder;
    private Integer noteCount;
}

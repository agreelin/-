package com.xueji.vo.category;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CategoryTreeVO {
    private Long id;
    private Long parentId;
    private String name;
    private String icon;
    private Integer sortOrder;
    private Integer noteCount;
    private List<CategoryTreeVO> children = new ArrayList<>();
}

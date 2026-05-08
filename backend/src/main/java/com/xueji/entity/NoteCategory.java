package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xueji.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("note_category")
public class NoteCategory extends BaseEntity {
    private Long userId;
    private Long parentId;
    private String name;
    private String icon;
    private Integer sortOrder;
}

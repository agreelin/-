package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xueji.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("note_tag")
public class NoteTag extends BaseEntity {
    private Long userId;
    private String name;
    private String color;
}

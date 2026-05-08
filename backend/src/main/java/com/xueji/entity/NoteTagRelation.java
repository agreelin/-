package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("note_tag_relation")
public class NoteTagRelation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long noteId;
    private Long tagId;
}

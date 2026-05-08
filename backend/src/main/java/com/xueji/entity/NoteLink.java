package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("note_link")
public class NoteLink {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long sourceNoteId;
    private Long targetNoteId;
    private String linkText;
    private String linkType;
    private LocalDateTime createTime;
}

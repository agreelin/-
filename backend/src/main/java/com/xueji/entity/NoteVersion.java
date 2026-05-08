package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("note_version")
public class NoteVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long noteId;
    private Long userId;
    private String title;
    private String content;
    private Long categoryId;
    private String cover;
    private Integer status;
    private Integer isTop;
    private Integer isStarred;
    private Integer wordCount;
    private String summary;
    private Integer versionNo;
    private String changeType;
    private LocalDateTime createTime;
}

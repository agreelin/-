package com.xueji.vo.note;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoteVersionVO {
    private Long id;
    private Long noteId;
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

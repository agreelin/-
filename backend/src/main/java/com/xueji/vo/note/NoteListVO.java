package com.xueji.vo.note;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoteListVO {
    private Long id;
    private String title;
    private String summary;
    private Long categoryId;
    private Integer isTop;
    private Integer isStarred;
    private Integer wordCount;
    private Integer viewCount;
    private Integer status;
    private LocalDateTime deleteTime;
    private LocalDateTime updateTime;
}

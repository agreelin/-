package com.xueji.vo.note;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoteVersionListVO {
    private Long id;
    private Long noteId;
    private String title;
    private Integer versionNo;
    private String changeType;
    private Integer wordCount;
    private String summary;
    private LocalDateTime createTime;
}

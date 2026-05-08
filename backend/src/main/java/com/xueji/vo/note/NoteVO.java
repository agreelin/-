package com.xueji.vo.note;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NoteVO {
    private Long id;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String content;
    private String summary;
    private String cover;
    private Integer isTop;
    private Integer isStarred;
    private Integer viewCount;
    private Integer wordCount;
    private Integer status;
    private Integer backlinkCount;
    private List<Long> tagIds;
    private List<String> tagNames;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xueji.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("note_info")
public class NoteInfo extends BaseEntity {
    private Long userId;
    private Long categoryId;
    private String title;
    private String content;
    private String summary;
    private String cover;
    private Integer isTop;
    private Integer isStarred;
    private Integer viewCount;
    private Integer wordCount;
    private Integer status;
    private LocalDateTime deleteTime;
}

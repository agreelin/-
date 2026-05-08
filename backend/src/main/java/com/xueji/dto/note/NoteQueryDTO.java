package com.xueji.dto.note;

import lombok.Data;

@Data
public class NoteQueryDTO {
    private String keyword;
    private Long categoryId;
    private Long tagId;
    private Integer status;
    private Integer isStarred;
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String sortBy = "updateTime";
}

package com.xueji.vo.backup;

import lombok.Data;

@Data
public class BackupResultVO {
    private Integer importedNotes;
    private Integer importedCategories;
    private Integer importedTags;
    private Integer skippedNotes;
    private Integer failedNotes;
}

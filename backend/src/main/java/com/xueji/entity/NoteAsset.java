package com.xueji.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xueji.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("note_asset")
public class NoteAsset extends BaseEntity {
    private Long userId;
    private Long noteId;
    private String assetType;
    private String originName;
    private String mimeType;
    private String fileExt;
    private Long fileSize;
    private String filePath;
    private String accessUrl;
    private String sha256;
    private String storageType;
}


package com.xueji.vo.note;

import lombok.Data;

@Data
public class NoteAssetVO {
    private Long id;
    private Long noteId;
    private String assetType;
    private String originName;
    private String mimeType;
    private Long fileSize;
    private String accessUrl;
    private String markdown;
}


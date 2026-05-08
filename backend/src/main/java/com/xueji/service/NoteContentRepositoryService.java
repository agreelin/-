package com.xueji.service;

public interface NoteContentRepositoryService {

    String saveContent(Long userId, Long noteId, String content);

    String readContent(String dbContent);

    void deleteContent(String dbContent);
}


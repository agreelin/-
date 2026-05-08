package com.xueji.service;

import com.xueji.dto.tag.TagAddDTO;
import com.xueji.dto.tag.TagUpdateDTO;
import com.xueji.vo.tag.TagVO;

import java.util.List;

public interface TagService {

    Long addTag(Long userId, TagAddDTO dto);

    void updateTag(Long userId, Long tagId, TagUpdateDTO dto);

    void deleteTag(Long userId, Long tagId);

    List<TagVO> listTags(Long userId);

    List<TagVO> tagCloud(Long userId);
}

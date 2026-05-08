package com.xueji.service;

import com.xueji.dto.web.WebSearchDTO;
import com.xueji.vo.web.WebSearchResultVO;

import java.util.List;

public interface WebSearchService {

    List<WebSearchResultVO> search(Long userId, WebSearchDTO dto);
}

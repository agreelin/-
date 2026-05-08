package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.dto.web.WebSearchDTO;
import com.xueji.service.WebSearchService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.web.WebSearchResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/web-search")
@RequiredArgsConstructor
public class WebSearchController {

    private final WebSearchService webSearchService;

    @GetMapping
    public Result<List<WebSearchResultVO>> search(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "engine", required = false) String engine,
            @RequestParam(value = "limit", required = false) Integer limit
    ) {
        Long userId = SecurityUtils.getCurrentUserId();

        WebSearchDTO dto = new WebSearchDTO();
        dto.setKeyword(keyword);
        dto.setEngine(engine);
        dto.setLimit(limit);
        return Result.success(webSearchService.search(userId, dto));
    }
}

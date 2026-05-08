package com.xueji.vo.statistics;

import lombok.Data;

import java.util.List;

@Data
public class OverviewVO {
    private Integer totalNotes;
    private Integer draftNotes;
    private Integer starredNotes;
    private Integer totalCategories;
    private Integer totalTags;
    private Integer totalLinks;
    private Integer weekNewNotes;
    private Integer monthNewNotes;
    private Long totalWords;
    private List<TrendDayVO> recentTrend;
    private List<CategoryStatVO> categoryTop10;
    private List<CategoryStatVO> tagTop10;
    private List<CategoryStatVO> topConnectedNotes;
}

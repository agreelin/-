package com.xueji.service;

import com.xueji.vo.statistics.HeatmapVO;
import com.xueji.vo.statistics.OverviewVO;
import com.xueji.vo.statistics.TrendDayVO;

import java.util.List;

public interface StatisticsService {

    OverviewVO getOverview(Long userId);

    HeatmapVO getLoginHeatmap(Long userId, Integer year);

    List<TrendDayVO> getMonthlyStats(Long userId, Integer year);

    List<TrendDayVO> getTrend(Long userId, Integer days);
}

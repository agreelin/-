package com.xueji.controller;

import com.xueji.common.Result;
import com.xueji.service.StatisticsService;
import com.xueji.utils.SecurityUtils;
import com.xueji.vo.statistics.HeatmapVO;
import com.xueji.vo.statistics.OverviewVO;
import com.xueji.vo.statistics.TrendDayVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/overview")
    public Result<OverviewVO> overview() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(statisticsService.getOverview(userId));
    }

    @GetMapping("/heatmap")
    public Result<HeatmapVO> heatmap(@RequestParam(value = "year", required = false) Integer year) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(statisticsService.getLoginHeatmap(userId, year));
    }

    @GetMapping("/monthly")
    public Result<List<TrendDayVO>> monthly(@RequestParam(value = "year", required = false) Integer year) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(statisticsService.getMonthlyStats(userId, year));
    }

    @GetMapping("/trend")
    public Result<List<TrendDayVO>> trend(@RequestParam(value = "days", required = false) Integer days) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(statisticsService.getTrend(userId, days));
    }
}

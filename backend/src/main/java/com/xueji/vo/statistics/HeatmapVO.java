package com.xueji.vo.statistics;

import lombok.Data;

import java.util.List;

@Data
public class HeatmapVO {
    private Integer year;
    private List<HeatmapDayVO> data;
}

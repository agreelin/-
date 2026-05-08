package com.xueji.vo.ai;

import lombok.Data;

@Data
public class TestResultVO {
    private boolean success;
    private long latencyMs;
    private String errorMessage;
}

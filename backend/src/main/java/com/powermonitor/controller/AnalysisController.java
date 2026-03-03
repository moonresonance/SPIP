package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.entity.HistoryStatistics;
import com.powermonitor.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据分析控制器
 * 仅负责参数接收和响应封装，业务逻辑委托给 AnalysisService
 */
@Tag(name = "数据分析", description = "负荷趋势分析、电能质量统计")
@RestController
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;

    @Operation(summary = "负荷趋势分析（历史统计数据）")
    @GetMapping("/load-trend")
    public R<List<HistoryStatistics>> loadTrend(
            @RequestParam(required = false)           Long    deviceId,
            @RequestParam(defaultValue = "2")         Integer statType,
            @RequestParam(required = false)           String  startTime,
            @RequestParam(required = false)           String  endTime) {
        return R.ok(analysisService.loadTrend(deviceId, statType, startTime, endTime));
    }

    @Operation(summary = "电能质量统计（THD/不平衡度趋势）")
    @GetMapping("/power-quality")
    public R<List<HistoryStatistics>> powerQuality(
            @RequestParam(required = false)           Long    deviceId,
            @RequestParam(defaultValue = "1")         Integer statType,
            @RequestParam(required = false)           String  startTime,
            @RequestParam(required = false)           String  endTime) {
        return R.ok(analysisService.powerQuality(deviceId, statType, startTime, endTime));
    }

    @Operation(summary = "统计区间总用电量(kWh)")
    @GetMapping("/total-energy")
    public R<Double> totalEnergy(
            @RequestParam(required = false) Long   deviceId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        return R.ok(analysisService.totalEnergy(deviceId, startTime, endTime));
    }
}

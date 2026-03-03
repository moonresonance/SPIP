package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.entity.RealtimeData;
import com.powermonitor.service.MonitorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 实时监控控制器
 * 仅负责参数接收和响应封装，业务逻辑委托给 MonitorService
 */
@Tag(name = "实时监控", description = "实时采集数据查询")
@RestController
@RequestMapping("/api/monitor")
@RequiredArgsConstructor
public class MonitorController {

    private final MonitorService monitorService;

    @Operation(summary = "查询所有设备最新实时数据")
    @GetMapping("/latest")
    public R<List<RealtimeData>> latestAll() {
        return R.ok(monitorService.latestAll());
    }

    @Operation(summary = "查询指定设备最新实时数据")
    @GetMapping("/latest/{deviceId}")
    public R<RealtimeData> latestByDevice(@PathVariable Long deviceId) {
        return R.ok(monitorService.latestByDevice(deviceId));
    }

    @Operation(summary = "查询指定设备时间范围内的历史数据")
    @GetMapping("/history/{deviceId}")
    public R<List<RealtimeData>> history(
            @PathVariable Long deviceId,
            @RequestParam String startTime,
            @RequestParam String endTime) {
        return R.ok(monitorService.history(deviceId, startTime, endTime));
    }

    @Operation(summary = "今日总用电量(kWh)")
    @GetMapping("/today-energy")
    public R<Double> todayEnergy() {
        return R.ok(monitorService.todayEnergy());
    }

    @Operation(summary = "上报实时数据（模拟IoT网关推送）")
    @PostMapping("/push")
    public R<Void> push(@RequestBody RealtimeData data) {
        monitorService.push(data);
        return R.ok("数据上报成功", null);
    }
}

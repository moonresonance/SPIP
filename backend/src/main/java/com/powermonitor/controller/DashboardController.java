package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.service.MonitorService;
import com.powermonitor.service.DeviceService;
import com.powermonitor.service.AlarmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 可视化大屏数据控制器
 * 仅负责聚合各 Service 的概览数据并响应，无业务逻辑
 */
@Tag(name = "可视化大屏", description = "仪表盘概览数据接口")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DeviceService deviceService;
    private final AlarmService alarmService;
    private final MonitorService monitorService;

    @Resource(name = "tdengineJdbcTemplate")
    private JdbcTemplate tdengineJdbcTemplate;

    @Operation(summary = "大屏概览数据（总设备数、告警数、今日用电量等）")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        Map<String, Object> data = new HashMap<>();

        // 设备统计
        Map<String, Object> deviceStats = deviceService.statistics();
        data.put("totalDevices", deviceStats.get("total"));
        data.put("runningDevices", deviceStats.get("running"));
        data.put("faultDevices", deviceStats.get("fault"));
        data.put("maintenanceDevices", deviceStats.get("maintenance"));

        // 告警统计
        data.put("unhandledAlarms", alarmService.countUnhandled());
        data.put("todayAlarmsByLevel", alarmService.countTodayByLevel());

        // 用电量 & 实时数据
        data.put("todayEnergy", monitorService.todayEnergy());
        data.put("latestData", monitorService.latestAll());

        return R.ok(data);
    }

    /**
     * 近 30 分钟全网有功功率趋势（按分钟聚合，来自 TDengine）
     * 返回格式: [ { ts: 毫秒时间戳, totalPower: 123.4 }, ... ]
     */
    @Operation(summary = "近30分钟全网有功功率趋势（TDengine）")
    @GetMapping("/trend")
    public R<List<Map<String, Object>>> trend() {
        try {
            // TDengine 正确的时间窗口聚合语法：INTERVAL(1m)
            // _wstart 是窗口起始时间戳（自动返回）
            String sql = "SELECT _wstart AS ts, SUM(active_power) AS total_power " +
                    "FROM kb_td.power_realtime_data " +
                    "WHERE ts >= NOW - 30m " +
                    "INTERVAL(1m) " +
                    "ORDER BY ts ASC";
            List<Map<String, Object>> rows = tdengineJdbcTemplate.queryForList(sql);
            return R.ok(rows);
        } catch (Exception e) {
            return R.ok(List.of());
        }
    }
}

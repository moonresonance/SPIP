package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 报表中心控制器
 * 仅负责参数接收和响应封装，业务逻辑委托给 ReportService
 */
@Tag(name = "报表中心", description = "报表预览与导出")
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /**
     * 报表在线预览
     * 返回聚合好的统计数据（KPI + 行列数据），供前端渲染在线预览及 CSV 导出
     */
    @Operation(summary = "生成报表预览数据")
    @GetMapping("/preview")
    public R<ReportPreview> preview(
            @RequestParam(required = false) List<Long> deviceIds,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "2") Integer statType,
            @RequestParam(required = false, defaultValue = "") String reportName) {
        return R.ok(reportService.preview(deviceIds, startTime, endTime, statType, reportName));
    }

    // ==================== 报表预览数据结构 ====================

    /** 报表预览响应体（嵌套在 Controller 内，与 Service 共用） */
    @Data
    public static class ReportPreview {
        /** 报表名称 */
        private String reportName;
        /** 统计起始时间 */
        private String startTime;
        /** 统计结束时间 */
        private String endTime;
        /** 统计粒度：1=小时 2=天 3=月 */
        private Integer statType;
        /** 总用电量（kWh） */
        private double totalEnergy;
        /** 最大功率（kW） */
        private double maxPower;
        /** 平均功率因数 */
        private double avgPowerFactor;
        /** 平均电压THD（%） */
        private double avgThdVoltage;
        /** 区间告警总数 */
        private int alarmCount;
        /** 数据行数 */
        private int rowCount;
        /** 列名列表（用于前端动态渲染表头） */
        private List<String> columns;
        /** 数据行（每行为列名→值的有序 Map） */
        private List<Map<String, Object>> rows;
    }
}

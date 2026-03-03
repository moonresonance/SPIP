package com.powermonitor.service.impl;

import com.powermonitor.controller.ReportController.ReportPreview;
import com.powermonitor.entity.HistoryStatistics;
import com.powermonitor.mapper.AlarmRecordMapper;
import com.powermonitor.mapper.DeviceInfoMapper;
import com.powermonitor.mapper.HistoryStatisticsMapper;
import com.powermonitor.service.ReportService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.powermonitor.entity.AlarmRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 报表生成服务实现
 * 聚合 realtime_data 数据，生成可供前端在线预览的报表结构
 */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final HistoryStatisticsMapper historyStatisticsMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final DeviceInfoMapper deviceInfoMapper;

    @Override
    public ReportPreview preview(List<Long> deviceIds, String startTime, String endTime,
                                  Integer statType, String reportName) {
        // 1. 查询趋势数据
        List<HistoryStatistics> rows = deviceIds == null || deviceIds.isEmpty()
                ? historyStatisticsMapper.selectTrend(null, statType, startTime, endTime)
                : deviceIds.stream()
                        .flatMap(id -> historyStatisticsMapper.selectTrend(id, statType, startTime, endTime).stream())
                        .sorted(Comparator.comparing(HistoryStatistics::getStatTime))
                        .collect(Collectors.toList());

        // 2. 查询区间告警数量（与所选设备绑定，未选设备则统计全部）
        long alarmCount = alarmRecordMapper.selectCount(
                new LambdaQueryWrapper<AlarmRecord>()
                        .in(deviceIds != null && !deviceIds.isEmpty(), AlarmRecord::getDeviceId, deviceIds)
                        .ge(startTime != null && !startTime.isBlank(), AlarmRecord::getAlarmTime, startTime)
                        .le(endTime   != null && !endTime.isBlank(),   AlarmRecord::getAlarmTime, endTime));

        // 3. 设备名称映射
        Map<Long, String> nameMap = new HashMap<>();
        if (deviceIds != null && !deviceIds.isEmpty()) {
            deviceInfoMapper.selectBatchIds(deviceIds).forEach(d -> nameMap.put(d.getId(), d.getDeviceName()));
        }

        // 4. 计算 KPI
        double totalEnergy = rows.stream().mapToDouble(r -> r.getTotalEnergy()    == null ? 0 : r.getTotalEnergy().doubleValue()).sum();
        double maxPower    = rows.stream().mapToDouble(r -> r.getMaxActivePower() == null ? 0 : r.getMaxActivePower().doubleValue()).max().orElse(0);
        double avgPf       = rows.stream().mapToDouble(r -> r.getAvgPowerFactor() == null ? 0 : r.getAvgPowerFactor().doubleValue()).average().orElse(0);

        // 5. 构建行数据
        List<Map<String, Object>> tableRows = new ArrayList<>();
        for (HistoryStatistics s : rows) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("时间",         s.getStatTime() != null ? s.getStatTime().toString().substring(0, 16) : "--");
            row.put("设备",         nameMap.getOrDefault(s.getDeviceId(), "设备#" + s.getDeviceId()));
            row.put("平均功率(kW)", s.getAvgActivePower());
            row.put("最大功率(kW)", s.getMaxActivePower());
            row.put("用电量(kWh)",  s.getTotalEnergy());
            row.put("平均电压(V)",  s.getAvgVoltageA());
            row.put("平均电流(A)",  s.getAvgCurrentA());
            row.put("功率因数",     s.getAvgPowerFactor());
            row.put("电压THD(%)",   s.getAvgThdVoltage());
            tableRows.add(row);
        }

        // 6. 组装 ReportPreview
        ReportPreview report = new ReportPreview();
        report.setReportName(reportName == null || reportName.isBlank() ? "用电统计报表" : reportName);
        report.setStartTime(startTime);
        report.setEndTime(endTime);
        report.setStatType(statType);
        report.setTotalEnergy(round(totalEnergy, 3));
        report.setMaxPower(round(maxPower, 2));
        report.setAvgPowerFactor(round(avgPf, 4));
        report.setAlarmCount((int) alarmCount);
        report.setRowCount(rows.size());
        report.setColumns(tableRows.isEmpty() ? List.of() : new ArrayList<>(tableRows.get(0).keySet()));
        report.setRows(tableRows);
        return report;
    }

    private double round(double val, int scale) {
        return new BigDecimal(val).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}

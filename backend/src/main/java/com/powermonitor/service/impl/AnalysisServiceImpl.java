package com.powermonitor.service.impl;

import com.powermonitor.entity.HistoryStatistics;
import com.powermonitor.service.AnalysisService;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据分析服务实现（数据来自 TDengine）
 * statType: 1-小时 INTERVAL(1h) 2-天 INTERVAL(1d) 3-月 INTERVAL(1n)
 */
@Service
public class AnalysisServiceImpl implements AnalysisService {

    @Resource(name = "tdengineJdbcTemplate")
    private JdbcTemplate tdengineJdbcTemplate;

    // ─── 负荷趋势 / 电能质量（同一接口，两者数据相同） ───────────────────────

    @Override
    public List<HistoryStatistics> loadTrend(Long deviceId, Integer statType,
            String startTime, String endTime) {
        return queryFromTDengine(deviceId, statType, startTime, endTime);
    }

    @Override
    public List<HistoryStatistics> powerQuality(Long deviceId, Integer statType,
            String startTime, String endTime) {
        return queryFromTDengine(deviceId, statType, startTime, endTime);
    }

    // ─── 区间总用电量 ─────────────────────────────────────────────────────────

    @Override
    public Double totalEnergy(Long deviceId, String startTime, String endTime) {
        String table = deviceId != null
                ? "kb_td.device_" + deviceId
                : "kb_td.power_realtime_data";
        StringBuilder sb = new StringBuilder(
                "SELECT SUM(positive_energy) AS total FROM ").append(table)
                .append(" WHERE 1=1");
        if (startTime != null && !startTime.isBlank())
            sb.append(" AND ts >= '").append(startTime).append("'");
        if (endTime != null && !endTime.isBlank())
            sb.append(" AND ts <= '").append(endTime).append("'");
        try {
            Double val = tdengineJdbcTemplate.queryForObject(sb.toString(), Double.class);
            return val != null ? val : 0.0;
        } catch (Exception e) {
            return 0.0;
        }
    }

    // ─── 私有：从 TDengine 按时间窗口聚合查询 ────────────────────────────────

    private List<HistoryStatistics> queryFromTDengine(Long deviceId, Integer statType,
            String startTime, String endTime) {
        // 粒度映射
        String interval = switch (statType != null ? statType : 2) {
            case 1 -> "1h";
            case 3 -> "1n";
            default -> "1d";
        };

        // 数据源：指定设备子表 or 超级表全设备
        String table = deviceId != null
                ? "kb_td.device_" + deviceId
                : "kb_td.power_realtime_data";

        StringBuilder sb = new StringBuilder(
                "SELECT _wstart AS stat_time," +
                        " AVG(active_power)   AS avg_ap," +
                        " MAX(active_power)   AS max_ap," +
                        " MIN(active_power)   AS min_ap," +
                        " AVG(voltage_a)      AS avg_va," +
                        " AVG(current_a)      AS avg_ca," +
                        " AVG(power_factor)   AS avg_pf," +
                        " SUM(positive_energy) AS tot_e," +
                        " MAX(active_power)   AS max_demand," +
                        " AVG(frequency)      AS avg_thd_v" + // 暂用 frequency 占 THD 位（TDengine 无 THD 字段）
                        " FROM ")
                .append(table).append(" WHERE 1=1");

        if (startTime != null && !startTime.isBlank())
            sb.append(" AND ts >= '").append(startTime).append("'");
        if (endTime != null && !endTime.isBlank())
            sb.append(" AND ts <= '").append(endTime).append("'");

        sb.append(" INTERVAL(").append(interval).append(")")
                .append(" ORDER BY stat_time ASC");

        try {
            return tdengineJdbcTemplate.query(sb.toString(), (rs, i) -> mapRow(rs, deviceId, statType));
        } catch (Exception e) {
            return List.of();
        }
    }

    private HistoryStatistics mapRow(ResultSet rs, Long deviceId, Integer statType) throws SQLException {
        HistoryStatistics h = new HistoryStatistics();
        h.setDeviceId(deviceId);
        h.setStatType(statType != null ? statType : 2);
        // stat_time
        try {
            Timestamp ts = rs.getTimestamp(1);
            if (ts != null)
                h.setStatTime(ts.toLocalDateTime());
        } catch (Exception ignore) {
        }
        h.setAvgActivePower(bd(rs, "avg_ap", 2));
        h.setMaxActivePower(bd(rs, "max_ap", 2));
        h.setMinActivePower(bd(rs, "min_ap", 2));
        h.setAvgVoltageA(bd(rs, "avg_va", 2));
        h.setAvgCurrentA(bd(rs, "avg_ca", 3));
        h.setAvgPowerFactor(bd(rs, "avg_pf", 4));
        h.setTotalEnergy(bd(rs, "tot_e", 2));
        h.setMaxDemand(bd(rs, "max_demand", 2));
        h.setAvgThdVoltage(bd(rs, "avg_thd_v", 2));
        return h;
    }

    private BigDecimal bd(ResultSet rs, String col, int scale) {
        try {
            double v = rs.getDouble(col);
            return rs.wasNull() ? null : BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }
}

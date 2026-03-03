package com.powermonitor.task;

import com.powermonitor.entity.HistoryStatistics;
import com.powermonitor.mapper.HistoryStatisticsMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 历史统计聚合任务
 * 每整点运行一次，把过去 1 小时的 realtime_data 聚合写入 history_statistics
 * 顺便按天/月维度更新 history_statistics（天：每天凌晨；月：每月1日凌晨）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HistoryAggregationTask {

    private final JdbcTemplate jdbcTemplate;
    private final HistoryStatisticsMapper historyStatisticsMapper;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 每小时整点执行：聚合上一小时的实时数据，写入 history_statistics（type=1）
     */
    @Async("dbPersistenceExecutor")
    @Scheduled(cron = "0 0 * * * *")
    public void aggregateHourly() {
        LocalDateTime now    = LocalDateTime.now();
        LocalDateTime start  = now.minusHours(1).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end    = start.plusHours(1).minusSeconds(1);
        String startStr = start.format(FMT);
        String endStr   = end.format(FMT);

        String sql = """
            INSERT INTO history_statistics
              (device_id, stat_type, stat_time,
               avg_active_power, max_active_power, min_active_power,
               avg_voltage_a, avg_current_a, avg_power_factor,
               total_energy, max_demand, avg_thd_voltage, avg_thd_current, create_time)
            SELECT
              r.device_id,
              1,
              '%s',
              ROUND(AVG(r.active_power),2),
              ROUND(MAX(r.active_power),2),
              ROUND(MIN(r.active_power),2),
              ROUND(AVG(r.voltage_a),2),
              ROUND(AVG(r.current_a),2),
              ROUND(AVG(r.power_factor),4),
              ROUND(SUM(r.active_power * 2 / 3600),4),
              ROUND(MAX(r.active_power),2),
              ROUND(AVG(COALESCE(r.voltage_thd_a,0)),2),
              ROUND(AVG(COALESCE(r.current_thd_a,0)),2),
              NOW()
            FROM realtime_data r
            WHERE r.collect_time BETWEEN '%s' AND '%s'
            GROUP BY r.device_id
            ON DUPLICATE KEY UPDATE
              avg_active_power  = VALUES(avg_active_power),
              max_active_power  = VALUES(max_active_power),
              min_active_power  = VALUES(min_active_power),
              total_energy      = VALUES(total_energy)
            """.formatted(startStr, startStr, endStr);

        try {
            int rows = jdbcTemplate.update(sql);
            log.info("每小时统计聚合完成：时间段 {} ~ {}，写入/更新 {} 条", startStr, endStr, rows);
        } catch (Exception e) {
            log.error("每小时统计聚合失败", e);
        }
    }

    /**
     * 每天凌晨 00:05 执行：聚合昨日按天统计（type=2）
     */
    @Async("dbPersistenceExecutor")
    @Scheduled(cron = "0 5 0 * * *")
    public void aggregateDaily() {
        LocalDateTime yesterday   = LocalDateTime.now().minusDays(1);
        String startStr = yesterday.withHour(0).withMinute(0).withSecond(0).format(FMT);
        String endStr   = yesterday.withHour(23).withMinute(59).withSecond(59).format(FMT);
        String dayStr   = startStr;

        String sql = """
            INSERT INTO history_statistics
              (device_id, stat_type, stat_time,
               avg_active_power, max_active_power, min_active_power,
               avg_voltage_a, avg_current_a, avg_power_factor,
               total_energy, max_demand, avg_thd_voltage, avg_thd_current, create_time)
            SELECT
              r.device_id, 2, '%s',
              ROUND(AVG(r.active_power),2), ROUND(MAX(r.active_power),2), ROUND(MIN(r.active_power),2),
              ROUND(AVG(r.voltage_a),2), ROUND(AVG(r.current_a),2), ROUND(AVG(r.power_factor),4),
              ROUND(SUM(r.active_power * 2 / 3600),4), ROUND(MAX(r.active_power),2),
              ROUND(AVG(COALESCE(r.voltage_thd_a,0)),2), ROUND(AVG(COALESCE(r.current_thd_a,0)),2), NOW()
            FROM realtime_data r
            WHERE r.collect_time BETWEEN '%s' AND '%s'
            GROUP BY r.device_id
            ON DUPLICATE KEY UPDATE avg_active_power = VALUES(avg_active_power), total_energy = VALUES(total_energy)
            """.formatted(dayStr, startStr, endStr);

        try {
            int rows = jdbcTemplate.update(sql);
            log.info("按天统计聚合完成：{}，写入/更新 {} 条", dayStr.substring(0,10), rows);
        } catch (Exception e) {
            log.error("按天统计聚合失败", e);
        }
    }

    /**
     * 每月1日 00:10 执行：聚合上月统计（type=3）
     */
    @Async("dbPersistenceExecutor")
    @Scheduled(cron = "0 10 0 1 * *")
    public void aggregateMonthly() {
        LocalDateTime lastMonth = LocalDateTime.now().minusMonths(1);
        String startStr = lastMonth.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).format(FMT);
        String endStr   = lastMonth.withDayOfMonth(lastMonth.toLocalDate().lengthOfMonth()).withHour(23).withMinute(59).withSecond(59).format(FMT);
        String monthStr = startStr;

        String sql = """
            INSERT INTO history_statistics
              (device_id, stat_type, stat_time,
               avg_active_power, max_active_power, min_active_power,
               avg_voltage_a, avg_current_a, avg_power_factor,
               total_energy, max_demand, avg_thd_voltage, avg_thd_current, create_time)
            SELECT
              r.device_id, 3, '%s',
              ROUND(AVG(r.active_power),2), ROUND(MAX(r.active_power),2), ROUND(MIN(r.active_power),2),
              ROUND(AVG(r.voltage_a),2), ROUND(AVG(r.current_a),2), ROUND(AVG(r.power_factor),4),
              ROUND(SUM(r.active_power * 2 / 3600),4), ROUND(MAX(r.active_power),2),
              ROUND(AVG(COALESCE(r.voltage_thd_a,0)),2), ROUND(AVG(COALESCE(r.current_thd_a,0)),2), NOW()
            FROM realtime_data r
            WHERE r.collect_time BETWEEN '%s' AND '%s'
            GROUP BY r.device_id
            ON DUPLICATE KEY UPDATE avg_active_power = VALUES(avg_active_power), total_energy = VALUES(total_energy)
            """.formatted(monthStr, startStr, endStr);

        try {
            int rows = jdbcTemplate.update(sql);
            log.info("按月统计聚合完成：{}，写入/更新 {} 条", monthStr.substring(0,7), rows);
        } catch (Exception e) {
            log.error("按月统计聚合失败", e);
        }
    }
}

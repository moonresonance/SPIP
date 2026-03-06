package com.powermonitor.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.RealtimeData;
import com.powermonitor.service.MonitorService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 实时监控服务实现
 * - 最新数据：优先从 Redis 读取（毫秒响应），Redis 为空时回退到 TDengine LAST_ROW
 * - 历史数据：从 TDengine 按时间范围查询
 * - 今日用电量：从 TDengine SUM 计算
 */
@Service
@RequiredArgsConstructor
public class MonitorServiceImpl implements MonitorService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    @Resource(name = "tdengineJdbcTemplate")
    private JdbcTemplate tdengineJdbcTemplate;

    // ─── 最新实时数据 ────────────────────────────────────────────────────────────

    @Override
    public List<RealtimeData> latestAll() {
        // 1. 优先从 Redis Hash 读取（DataSimulatorTask 每2秒刷新）
        Map<Object, Object> redisMap = redisTemplate.opsForHash().entries(RedisKeys.REALTIME_DATA);
        if (!redisMap.isEmpty()) {
            List<RealtimeData> result = new ArrayList<>();
            for (Object value : redisMap.values()) {
                try {
                    result.add(objectMapper.convertValue(value, RealtimeData.class));
                } catch (Exception ignore) {
                }
            }
            return result;
        }

        // 2. Redis 无数据时（刚启动、Redis 重启），回退到 TDengine LAST_ROW 查最新
        return queryLastRowFromTDengine();
    }

    @Override
    public RealtimeData latestByDevice(Long deviceId) {
        // 先查 Redis；Redis 无数据则查 TDengine 对应子表的 LAST_ROW
        Object cached = redisTemplate.opsForHash().get(RedisKeys.REALTIME_DATA, "DEV" + deviceId);
        if (cached != null) {
            try {
                return objectMapper.convertValue(cached, RealtimeData.class);
            } catch (Exception ignore) {
            }
        }
        String sql = "SELECT ts, voltage_a, voltage_b, voltage_c, current_a, current_b, current_c," +
                " active_power, reactive_power, apparent_power, power_factor, frequency," +
                " positive_energy, negative_energy, temperature," +
                " device_id, device_name" +
                " FROM kb_td.device_" + deviceId + " ORDER BY ts DESC LIMIT 1";
        List<RealtimeData> rows = tdengineJdbcTemplate.query(sql, (rs, i) -> mapRow(rs));
        return rows.isEmpty() ? null : rows.get(0);
    }

    // ─── 历史数据（来自 TDengine） ─────────────────────────────────────────────

    @Override
    public List<RealtimeData> history(Long deviceId, String startTime, String endTime) {
        String sql = String.format(
                "SELECT ts, voltage_a, voltage_b, voltage_c, current_a, current_b, current_c," +
                        " active_power, reactive_power, apparent_power, power_factor, frequency," +
                        " positive_energy, negative_energy, temperature, device_id, device_name" +
                        " FROM kb_td.device_%d" +
                        " WHERE ts >= '%s' AND ts <= '%s'" +
                        " ORDER BY ts ASC LIMIT 2000",
                deviceId, startTime, endTime);
        try {
            return tdengineJdbcTemplate.query(sql, (rs, i) -> mapRow(rs));
        } catch (Exception e) {
            return List.of();
        }
    }

    // ─── 今日用电量（TDengine SUM） ───────────────────────────────────────────

    @Override
    public Double todayEnergy() {
        String sql = "SELECT SUM(positive_energy) AS total FROM kb_td.power_realtime_data" +
                " WHERE ts >= TODAY()";
        try {
            Double val = tdengineJdbcTemplate.queryForObject(sql, Double.class);
            return val != null ? val : 0.0;
        } catch (Exception e) {
            return 0.0;
        }
    }

    // ─── 上报数据（推入 Redis 队列，由 DataPersistenceTask 异步写 TDengine） ──

    @Override
    public void push(RealtimeData data) {
        redisTemplate.opsForHash().put(RedisKeys.REALTIME_DATA, String.valueOf(data.getDeviceId()), data);
        redisTemplate.opsForList().rightPush(RedisKeys.REALTIME_DATA_QUEUE, data);
    }

    // ─── 私有辅助方法 ─────────────────────────────────────────────────────────

    /** 从 TDengine 超级表查每个设备的最新一条记录 */
    private List<RealtimeData> queryLastRowFromTDengine() {
        String sql = "SELECT LAST_ROW(ts), voltage_a, voltage_b, voltage_c," +
                " current_a, current_b, current_c," +
                " active_power, reactive_power, apparent_power, power_factor, frequency," +
                " positive_energy, negative_energy, temperature, device_id, device_name" +
                " FROM kb_td.power_realtime_data PARTITION BY device_id";
        try {
            return tdengineJdbcTemplate.query(sql, (rs, i) -> mapRow(rs));
        } catch (Exception e) {
            return List.of();
        }
    }

    /** 将 TDengine 查询结果行映射到 RealtimeData */
    private RealtimeData mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        RealtimeData d = new RealtimeData();
        // ts 字段（LAST_ROW 返回列名可能带括号，优先用 index 1）
        try {
            d.setCollectTime(rs.getTimestamp(1).toLocalDateTime());
        } catch (Exception ignore) {
        }
        d.setVoltageA(bd(rs, "voltage_a"));
        d.setVoltageB(bd(rs, "voltage_b"));
        d.setVoltageC(bd(rs, "voltage_c"));
        d.setCurrentA(bd(rs, "current_a"));
        d.setCurrentB(bd(rs, "current_b"));
        d.setCurrentC(bd(rs, "current_c"));
        d.setActivePower(bd(rs, "active_power"));
        d.setReactivePower(bd(rs, "reactive_power"));
        d.setApparentPower(bd(rs, "apparent_power"));
        d.setPowerFactor(bd(rs, "power_factor"));
        d.setFrequency(bd(rs, "frequency"));
        d.setPositiveEnergy(bd(rs, "positive_energy"));
        d.setNegativeEnergy(bd(rs, "negative_energy"));
        d.setTemperature(bd(rs, "temperature"));
        try {
            d.setDeviceId(rs.getLong("device_id"));
        } catch (Exception ignore) {
        }
        try {
            d.setDeviceName(rs.getString("device_name"));
        } catch (Exception ignore) {
        }
        return d;
    }

    private BigDecimal bd(java.sql.ResultSet rs, String col) {
        try {
            double v = rs.getDouble(col);
            return rs.wasNull() ? null : BigDecimal.valueOf(v).setScale(4, java.math.RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }
}

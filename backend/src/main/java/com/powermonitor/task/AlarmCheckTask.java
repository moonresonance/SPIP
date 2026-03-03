package com.powermonitor.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.AlarmRecord;
import com.powermonitor.entity.AlarmRule;
import com.powermonitor.entity.RealtimeData;
import com.powermonitor.mapper.AlarmRecordMapper;
import com.powermonitor.mapper.AlarmRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 模拟告警检查任务
 * 每 30 秒执行一次，从 Redis 读取最新数据，随机将某设备数据放大超过告警阈值，
 * 产生一条实际告警记录写入 DB。
 * 每台设备在 5 分钟内不会重复产生同一类告警，避免刷屏。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmCheckTask {

    private final RedisTemplate<String, Object> redisTemplate;
    private final AlarmRuleMapper alarmRuleMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final ObjectMapper objectMapper;

    private final Random random = new Random();
    /** 告警抑制 key 前缀，避免同一设备同类规则短时间内刷屏 */
    private static final String SUPPRESS_PREFIX = "pm:alarm:suppress:";

    // 每次最多触发 1 台设备告警，30s 一次
    @Scheduled(fixedRate = 30000)
    public void checkAndSimulateAlarms() {
        Map<Object, Object> redisMap = redisTemplate.opsForHash().entries(RedisKeys.REALTIME_DATA);
        if (redisMap.isEmpty()) return;

        // 从 Redis 读取告警规则（优先走缓存，避免频繁查 MySQL）
        List<AlarmRule> rules = getRulesFromRedis();
        if (rules.isEmpty()) return;

        // 随机挑一台设备
        Object[] values = redisMap.values().toArray();
        if (values.length == 0) return;
        Object rawData = values[random.nextInt(values.length)];
        if (!(rawData instanceof RealtimeData data)) return;

        // 随机挑一条规则进行匹配（倾向触发 30% 概率）
        if (random.nextDouble() > 0.30) return;

        AlarmRule rule = rules.get(random.nextInt(rules.size()));

        // 抑制同一设备 + 同一规则在 5 分钟内重复告警
        String suppressKey = SUPPRESS_PREFIX + data.getDeviceId() + ":" + rule.getId();
        if (Boolean.TRUE.equals(redisTemplate.hasKey(suppressKey))) return;

        // 计算模拟实际值（故意超限：取上限值 * 1.05 ~ 1.2，或下限值 * 0.8 ~ 0.95）
        BigDecimal actual = computeSpikeValue(data, rule);
        if (actual == null) return;

        boolean triggered = isTriggered(actual, rule);
        if (!triggered) return;

        // 写入告警记录
        AlarmRecord record = new AlarmRecord();
        record.setAlarmNo("ALM" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0,4).toUpperCase());
        record.setDeviceId(data.getDeviceId());
        record.setRuleId(rule.getId());
        record.setAlarmType(1);
        record.setAlarmLevel(rule.getAlarmLevel());
        record.setParamCode(rule.getParamCode());
        record.setParamName(rule.getParamName());
        record.setActualValue(actual);
        record.setThresholdValue(rule.getUpperLimit() != null ? rule.getUpperLimit() : rule.getLowerLimit());
        record.setAlarmTitle(rule.getRuleName() + " 越限告警");
        record.setAlarmContent(String.format("设备 deviceId=%d 的参数 [%s] 当前值 %.4f，触发规则 [%s]",
                data.getDeviceId(), rule.getParamName(), actual.doubleValue(), rule.getRuleName()));
        record.setAlarmTime(LocalDateTime.now());
        record.setStatus(0);
        record.setIsPush(0);
        alarmRecordMapper.insert(record);

        // 设置 5 分钟抑制
        redisTemplate.opsForValue().set(suppressKey, "1", 5, TimeUnit.MINUTES);

        log.info("模拟告警触发 → 设备={}, 规则={}, 实际值={}", data.getDeviceId(), rule.getRuleName(), actual);
    }

    /**
     * 根据规则字段名从 RealtimeData 取基础值，然后放大使其超限
     */
    private BigDecimal computeSpikeValue(RealtimeData data, AlarmRule rule) {
        String code = rule.getParamCode();
        if (code == null) return null;
        BigDecimal base;
        switch (code.toLowerCase()) {
            case "voltage_a", "voltagea" -> base = data.getVoltageA();
            case "current_a", "currenta" -> base = data.getCurrentA();
            case "active_power", "activepower" -> base = data.getActivePower();
            case "power_factor", "powerfactor" -> base = data.getPowerFactor();
            case "frequency" -> base = data.getFrequency();
            default -> base = data.getActivePower();
        }
        if (base == null || base.compareTo(BigDecimal.ZERO) <= 0) return null;

        // conditionType=1 → 超上限：spike = upperLimit * 1.05 ~ 1.15
        if (rule.getConditionType() != null && rule.getConditionType() == 2) {
            // 低于下限
            if (rule.getLowerLimit() != null) {
                double factor = 0.75 + random.nextDouble() * 0.15;  // 0.75~0.90
                return rule.getLowerLimit().multiply(new BigDecimal(String.valueOf(factor)))
                        .setScale(4, java.math.RoundingMode.HALF_UP);
            }
        } else {
            // 超上限
            if (rule.getUpperLimit() != null) {
                double factor = 1.05 + random.nextDouble() * 0.10;  // 1.05~1.15
                return rule.getUpperLimit().multiply(new BigDecimal(String.valueOf(factor)))
                        .setScale(4, java.math.RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    private boolean isTriggered(BigDecimal actual, AlarmRule rule) {
        if (rule.getConditionType() == null) return false;
        return switch (rule.getConditionType()) {
            case 1 -> rule.getUpperLimit() != null && actual.compareTo(rule.getUpperLimit()) > 0;
            case 2 -> rule.getLowerLimit() != null && actual.compareTo(rule.getLowerLimit()) < 0;
            case 3 -> (rule.getUpperLimit() != null && actual.compareTo(rule.getUpperLimit()) > 0)
                   || (rule.getLowerLimit() != null && actual.compareTo(rule.getLowerLimit()) < 0);
            default -> false;
        };
    }

    /**
     * 从 Redis 读取启用状态的告警规则，兜底时查 MySQL
     */
    private List<AlarmRule> getRulesFromRedis() {
        List<AlarmRule> rules = new ArrayList<>();
        Map<Object, Object> redisRules = redisTemplate.opsForHash().entries(RedisKeys.ALARM_RULES);
        for (Object v : redisRules.values()) {
            try {
                AlarmRule rule = objectMapper.convertValue(v, AlarmRule.class);
                if (rule.getEnabled() != null && rule.getEnabled() == 1) {
                    rules.add(rule);
                }
            } catch (Exception ignore) {}
        }
        // 如果 Redis 为空（刚启动时 AlarmController @PostConstruct 还没执行），降级到 MySQL
        if (rules.isEmpty()) {
            rules = alarmRuleMapper.selectList(
                    new LambdaQueryWrapper<AlarmRule>().eq(AlarmRule::getEnabled, 1));
        }
        return rules;
    }
}

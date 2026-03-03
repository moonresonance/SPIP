package com.powermonitor.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.AlarmRecord;
import com.powermonitor.entity.AlarmRule;
import com.powermonitor.mapper.AlarmRecordMapper;
import com.powermonitor.mapper.AlarmRuleMapper;
import com.powermonitor.service.AlarmService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 告警服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmServiceImpl implements AlarmService {

    private final AlarmRecordMapper alarmRecordMapper;
    private final AlarmRuleMapper alarmRuleMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    // ==================== 启动时预加载告警规则到 Redis ====================

    @PostConstruct
    @Override
    public void preloadAlarmRules() {
        try {
            List<AlarmRule> rules = alarmRuleMapper.selectList(
                    new LambdaQueryWrapper<AlarmRule>().eq(AlarmRule::getDeleted, 0));
            redisTemplate.delete(RedisKeys.ALARM_RULES);
            for (AlarmRule rule : rules) {
                redisTemplate.opsForHash().put(RedisKeys.ALARM_RULES, rule.getId().toString(), rule);
            }
            log.info("告警规则预加载完成，共 {} 条规则写入 Redis", rules.size());
        } catch (Exception e) {
            log.error("告警规则预加载失败", e);
        }
    }

    // ==================== 告警记录 ====================

    @Override
    public IPage<AlarmRecord> pageRecords(long current, long size, Long deviceId,
                                           Integer status, Integer alarmLevel,
                                           String startTime, String endTime) {
        Page<AlarmRecord> page = new Page<>(current, size);
        return alarmRecordMapper.selectPageWithDevice(page, deviceId, status, alarmLevel, startTime, endTime);
    }

    @Override
    public Integer countUnhandled() {
        return alarmRecordMapper.countUnhandled();
    }

    @Override
    public List<Map<String, Object>> countTodayByLevel() {
        return alarmRecordMapper.countTodayByLevel();
    }

    @Override
    public void confirm(Long id) {
        AlarmRecord alarm = new AlarmRecord();
        alarm.setId(id);
        alarm.setStatus(1);
        alarmRecordMapper.updateById(alarm);
    }

    @Override
    public void handle(Long id, String handleNote, Long handlerId) {
        AlarmRecord alarm = new AlarmRecord();
        alarm.setId(id);
        alarm.setStatus(2);
        alarm.setHandlerId(handlerId);
        alarm.setHandleTime(LocalDateTime.now());
        alarm.setHandleNote(handleNote);
        alarmRecordMapper.updateById(alarm);
    }

    @Override
    public void close(Long id) {
        AlarmRecord alarm = new AlarmRecord();
        alarm.setId(id);
        alarm.setStatus(3);
        alarm.setRestoreTime(LocalDateTime.now());
        alarmRecordMapper.updateById(alarm);
    }

    // ==================== 告警规则（写透 Redis） ====================

    @Override
    public List<AlarmRule> listRules() {
        return alarmRuleMapper.selectList(
                new LambdaQueryWrapper<AlarmRule>().eq(AlarmRule::getDeleted, 0)
                        .orderByAsc(AlarmRule::getId));
    }

    @Override
    @Transactional
    public void addRule(AlarmRule rule) {
        alarmRuleMapper.insert(rule);
        redisTemplate.opsForHash().put(RedisKeys.ALARM_RULES, rule.getId().toString(), rule);
    }

    @Override
    @Transactional
    public void updateRule(Long id, AlarmRule rule) {
        rule.setId(id);
        alarmRuleMapper.updateById(rule);
        AlarmRule latest = alarmRuleMapper.selectById(id);
        if (latest != null && latest.getDeleted() == 0) {
            redisTemplate.opsForHash().put(RedisKeys.ALARM_RULES, id.toString(), latest);
        } else {
            redisTemplate.opsForHash().delete(RedisKeys.ALARM_RULES, id.toString());
        }
    }

    @Override
    @Transactional
    public void deleteRule(Long id) {
        alarmRuleMapper.deleteById(id);
        redisTemplate.opsForHash().delete(RedisKeys.ALARM_RULES, id.toString());
    }

    @Override
    @Transactional
    public void toggleRule(Long id, Integer enabled) {
        AlarmRule rule = new AlarmRule();
        rule.setId(id);
        rule.setEnabled(enabled);
        alarmRuleMapper.updateById(rule);
        AlarmRule latest = alarmRuleMapper.selectById(id);
        if (latest != null && latest.getEnabled() == 1) {
            redisTemplate.opsForHash().put(RedisKeys.ALARM_RULES, id.toString(), latest);
        } else {
            redisTemplate.opsForHash().delete(RedisKeys.ALARM_RULES, id.toString());
        }
    }
}

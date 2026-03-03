package com.powermonitor.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.powermonitor.entity.AlarmRecord;
import com.powermonitor.entity.AlarmRule;

import java.util.List;
import java.util.Map;

/**
 * 告警服务接口
 */
public interface AlarmService {

    /** 分页查询告警记录 */
    IPage<AlarmRecord> pageRecords(long current, long size, Long deviceId,
                                   Integer status, Integer alarmLevel,
                                   String startTime, String endTime);

    /** 未确认告警数量 */
    Integer countUnhandled();

    /** 今日各级别告警统计 */
    List<Map<String, Object>> countTodayByLevel();

    /** 确认告警 */
    void confirm(Long id);

    /** 处理告警 */
    void handle(Long id, String handleNote, Long handlerId);

    /** 关闭告警 */
    void close(Long id);

    // ---- 告警规则 ----

    /** 查询所有告警规则 */
    List<AlarmRule> listRules();

    /** 新增告警规则（并同步 Redis） */
    void addRule(AlarmRule rule);

    /** 更新告警规则（并同步 Redis） */
    void updateRule(Long id, AlarmRule rule);

    /** 删除告警规则（并同步 Redis） */
    void deleteRule(Long id);

    /** 启用/禁用告警规则（并同步 Redis） */
    void toggleRule(Long id, Integer enabled);

    /** 启动时预加载规则到 Redis */
    void preloadAlarmRules();
}

package com.powermonitor.common;

/**
 * Redis Key 常量统一定义
 */
public interface RedisKeys {

    /**
     * 设备实时数据 Hash 结构 Key
     * 数据结构: Hash
     * Field: 设备编号 (deviceCode)
     * Value: RealtimeData 对象的 JSON 字符串
     */
    String REALTIME_DATA = "pm:realtime:data";

    /**
     * 需要写入数据库的设备数据队列
     * 数据结构: List (消息队列)
     * Value: RealtimeData 对象的 JSON 字符串
     */
    String REALTIME_DATA_QUEUE = "pm:realtime:data_queue";

    /**
     * 告警规则缓存
     * 数据结构: Hash
     * Field: 规则ID (ruleId)
     * Value: AlarmRule 对象 JSON
     */
    String ALARM_RULES = "pm:alarm:rules";
}

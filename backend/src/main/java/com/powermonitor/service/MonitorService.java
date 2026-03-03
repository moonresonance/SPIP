package com.powermonitor.service;

import com.powermonitor.entity.RealtimeData;

import java.util.List;

/**
 * 实时监控服务接口
 */
public interface MonitorService {

    /** 获取所有设备最新实时数据（优先 Redis） */
    List<RealtimeData> latestAll();

    /** 获取指定设备最新实时数据 */
    RealtimeData latestByDevice(Long deviceId);

    /** 查询指定设备时间范围历史数据 */
    List<RealtimeData> history(Long deviceId, String startTime, String endTime);

    /** 今日总用电量 */
    Double todayEnergy();

    /** 上报实时数据 */
    void push(RealtimeData data);
}

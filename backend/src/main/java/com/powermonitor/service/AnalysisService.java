package com.powermonitor.service;

import com.powermonitor.entity.HistoryStatistics;

import java.util.List;

/**
 * 数据分析服务接口
 */
public interface AnalysisService {

    /** 负荷趋势分析 */
    List<HistoryStatistics> loadTrend(Long deviceId, Integer statType,
                                       String startTime, String endTime);

    /** 电能质量统计（THD/不平衡度趋势） */
    List<HistoryStatistics> powerQuality(Long deviceId, Integer statType,
                                          String startTime, String endTime);

    /** 区间总用电量(kWh) */
    Double totalEnergy(Long deviceId, String startTime, String endTime);
}

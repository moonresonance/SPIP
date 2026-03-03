package com.powermonitor.service.impl;

import com.powermonitor.entity.HistoryStatistics;
import com.powermonitor.mapper.HistoryStatisticsMapper;
import com.powermonitor.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 数据分析服务实现
 */
@Service
@RequiredArgsConstructor
public class AnalysisServiceImpl implements AnalysisService {

    private final HistoryStatisticsMapper historyStatisticsMapper;

    @Override
    public List<HistoryStatistics> loadTrend(Long deviceId, Integer statType,
                                              String startTime, String endTime) {
        return historyStatisticsMapper.selectTrend(deviceId, statType, startTime, endTime);
    }

    @Override
    public List<HistoryStatistics> powerQuality(Long deviceId, Integer statType,
                                                 String startTime, String endTime) {
        return historyStatisticsMapper.selectTrend(deviceId, statType, startTime, endTime);
    }

    @Override
    public Double totalEnergy(Long deviceId, String startTime, String endTime) {
        Double energy = historyStatisticsMapper.sumEnergy(deviceId, startTime, endTime);
        return energy != null ? energy : 0.0;
    }
}

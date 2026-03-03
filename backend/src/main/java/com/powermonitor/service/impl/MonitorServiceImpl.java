package com.powermonitor.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.RealtimeData;
import com.powermonitor.mapper.RealtimeDataMapper;
import com.powermonitor.service.MonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 实时监控服务实现
 */
@Service
@RequiredArgsConstructor
public class MonitorServiceImpl implements MonitorService {

    private final RealtimeDataMapper realtimeDataMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public List<RealtimeData> latestAll() {
        List<RealtimeData> result = new ArrayList<>();
        Map<Object, Object> redisMap = redisTemplate.opsForHash().entries(RedisKeys.REALTIME_DATA);
        for (Object value : redisMap.values()) {
            try {
                result.add(objectMapper.convertValue(value, RealtimeData.class));
            } catch (Exception ignore) {}
        }
        // 当 Redis 没有数据（刚启动），从数据库补偿读取
        if (result.isEmpty()) {
            result = realtimeDataMapper.selectLatestAll();
        }
        return result;
    }

    @Override
    public RealtimeData latestByDevice(Long deviceId) {
        return realtimeDataMapper.selectLatestByDeviceId(deviceId);
    }

    @Override
    public List<RealtimeData> history(Long deviceId, String startTime, String endTime) {
        return realtimeDataMapper.selectByDeviceAndTimeRange(deviceId, startTime, endTime);
    }

    @Override
    public Double todayEnergy() {
        Double energy = realtimeDataMapper.sumTodayEnergy();
        return energy != null ? energy : 0.0;
    }

    @Override
    public void push(RealtimeData data) {
        realtimeDataMapper.insert(data);
    }
}

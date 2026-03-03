package com.powermonitor.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.DeviceInfo;
import com.powermonitor.entity.RealtimeData;
import com.powermonitor.mapper.DeviceInfoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * 实时数据后端模拟任务
 * 每 2 秒为所有“运行中(1)”的设备生成并波动数据，存入 Redis
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSimulatorTask {

    private final DeviceInfoMapper deviceMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final Random random = new Random();

    // 缓存所有运行中的设备信息，避免每次循环查数据库
    private List<DeviceInfo> runningDevices;

    @PostConstruct
    public void init() {
        loadRunningDevices();
    }

    /**
     * 每 1 分钟同步一次在线设备列表（处理设备停运、上线等状态变化）
     */
    @Scheduled(fixedRate = 60000)
    public void loadRunningDevices() {
        runningDevices = deviceMapper.selectList(
                new LambdaQueryWrapper<DeviceInfo>().eq(DeviceInfo::getStatus, 1));
        log.debug("刷新模拟数据设备列表，共 {} 台运行中", runningDevices.size());
    }

    /**
     * 每 2 秒模拟一次数据并刷入 Redis (前端从 Redis 获取)
     */
    @Scheduled(fixedRate = 2000)
    public void generateRealtimeData() {
        if (runningDevices == null || runningDevices.isEmpty())
            return;

        LocalDateTime now = LocalDateTime.now();

        for (DeviceInfo device : runningDevices) {
            // 获取上一次的值（如果没有则初始化一组基准值）
            RealtimeData lastData = (RealtimeData) redisTemplate.opsForHash().get(RedisKeys.REALTIME_DATA,
                    device.getDeviceCode());
            RealtimeData newData = fluctuateData(device, lastData, now);

            // 1. 更新最新快照到 Redis Hash，供前端大屏极速读取
            redisTemplate.opsForHash().put(RedisKeys.REALTIME_DATA, device.getDeviceCode(), newData);

            // 2. 将数据推入 Redis 队列，供异步任务批量持久化到 MySQL
            redisTemplate.opsForList().rightPush(RedisKeys.REALTIME_DATA_QUEUE, newData);
        }
    }

    /**
     * 在上一次数据基础上进行小幅度随机波动
     */
    private RealtimeData fluctuateData(DeviceInfo device, RealtimeData last, LocalDateTime now) {
        RealtimeData data = new RealtimeData();
        data.setDeviceId(device.getId());
        data.setDeviceName(device.getDeviceName());
        data.setCollectTime(now);

        if (last == null) {
            // 初始化基准值 (不同类型设备给不同的初始基准)
            boolean isTransformer = device.getDeviceCode().contains("TR");
            data.setVoltageA(new BigDecimal(isTransformer ? "10500.0" : "220.0"));
            data.setVoltageB(new BigDecimal(isTransformer ? "10500.0" : "220.0"));
            data.setVoltageC(new BigDecimal(isTransformer ? "10500.0" : "220.0"));
            data.setCurrentA(new BigDecimal(isTransformer ? "50.0" : "15.0"));
            data.setCurrentB(new BigDecimal(isTransformer ? "50.0" : "15.0"));
            data.setCurrentC(new BigDecimal(isTransformer ? "50.0" : "15.0"));
            data.setActivePower(new BigDecimal(isTransformer ? "900.0" : "10.0"));
            data.setReactivePower(new BigDecimal(isTransformer ? "100.0" : "1.0"));
            data.setPowerFactor(new BigDecimal("0.9800"));
            data.setFrequency(new BigDecimal("50.00"));
            data.setPositiveEnergy(new BigDecimal("0.0"));
        } else {
            // 随机波动 ±2%
            data.setVoltageA(fluctuateBigDecimal(last.getVoltageA(), 0.02));
            data.setVoltageB(fluctuateBigDecimal(last.getVoltageB(), 0.02));
            data.setVoltageC(fluctuateBigDecimal(last.getVoltageC(), 0.02));
            // 电流随机波动 ±5%
            data.setCurrentA(fluctuateBigDecimal(last.getCurrentA(), 0.05));
            data.setCurrentB(fluctuateBigDecimal(last.getCurrentB(), 0.05));
            data.setCurrentC(fluctuateBigDecimal(last.getCurrentC(), 0.05));
            // 功率波动 ±5%
            data.setActivePower(fluctuateBigDecimal(last.getActivePower(), 0.05));
            data.setReactivePower(fluctuateBigDecimal(last.getReactivePower(), 0.05));
            // 功率因数 0.90 ~ 1.00
            data.setPowerFactor(clamp(fluctuateBigDecimal(last.getPowerFactor(), 0.01), "0.9000", "1.0000"));
            // 频率 49.5 ~ 50.5
            data.setFrequency(clamp(fluctuateBigDecimal(last.getFrequency(), 0.005), "49.50", "50.50"));
            // 累计电能只增不减 (根据功率简单累加模拟)
            BigDecimal addedEnergy = data.getActivePower().multiply(new BigDecimal("2")).divide(new BigDecimal("3600"),
                    4, RoundingMode.HALF_UP);
            data.setPositiveEnergy(last.getPositiveEnergy().add(addedEnergy));
        }
        return data;
    }

    private BigDecimal fluctuateBigDecimal(BigDecimal base, double maxPercent) {
        if (base == null)
            return BigDecimal.ZERO;
        double change = 1 + (random.nextDouble() * 2 - 1) * maxPercent;
        return base.multiply(new BigDecimal(String.valueOf(change))).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal clamp(BigDecimal val, String minStr, String maxStr) {
        BigDecimal min = new BigDecimal(minStr);
        BigDecimal max = new BigDecimal(maxStr);
        if (val.compareTo(min) < 0)
            return min;
        if (val.compareTo(max) > 0)
            return max;
        return val;
    }
}

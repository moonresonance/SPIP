package com.powermonitor.task;

import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.RealtimeData;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 实时数据持久化任务
 * 从 Redis 队列中弹出由于前端高频产生的模拟数据，批量写入 TDengine
 */
@Slf4j
@Component
public class DataPersistenceTask {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource(name = "tdengineJdbcTemplate")
    private JdbcTemplate tdengineJdbcTemplate;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /**
     * 每 10 秒执行一次，从队列中取走数据做批量插入
     */
    @Async("dbPersistenceExecutor")
    @Scheduled(fixedRate = 10000)
    public void persistRealtimeDataToDB() {
        Long size = redisTemplate.opsForList().size(RedisKeys.REALTIME_DATA_QUEUE);
        if (size == null || size == 0)
            return;

        int batchSize = Math.min(size.intValue(), 500);
        List<RealtimeData> list = new ArrayList<>();

        for (int i = 0; i < batchSize; i++) {
            RealtimeData data = (RealtimeData) redisTemplate.opsForList().leftPop(RedisKeys.REALTIME_DATA_QUEUE);
            if (data != null) {
                list.add(data);
            }
        }

        if (!list.isEmpty()) {
            try {
                List<String> sqls = new ArrayList<>();
                for (RealtimeData data : list) {
                    // TDengine 自动建表语法: INSERT INTO db.subtable USING db.supertable TAGS (...)
                    // VALUES (...)
                    String subTableName = "device_" + data.getDeviceId();
                    String sql = String.format(
                            "INSERT INTO %s USING power_realtime_data TAGS (%d, '%s', '%s') VALUES " +
                                    "('%s', %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f, %f)",
                            subTableName,
                            data.getDeviceId(),
                            data.getDeviceName(), // device_code is not in RealtimeData, we use name temporarily unless
                                                  // we join it
                            data.getDeviceName(),
                            data.getCollectTime().format(FORMATTER),
                            data.getVoltageA(), data.getVoltageB(), data.getVoltageC(),
                            data.getVoltageAb(), data.getVoltageBc(), data.getVoltageCa(),
                            data.getCurrentA(), data.getCurrentB(), data.getCurrentC(), data.getCurrentN(),
                            data.getActivePower(), data.getReactivePower(), data.getApparentPower(),
                            data.getPowerFactor(), data.getFrequency(),
                            data.getVoltageThdA(), data.getVoltageThdB(), data.getVoltageThdC(),
                            data.getCurrentThdA(), data.getCurrentThdB(), data.getCurrentThdC(),
                            data.getVoltageUnbalance(), data.getCurrentUnbalance(),
                            data.getPositiveEnergy(), data.getNegativeEnergy(), data.getTemperature());
                    sqls.add(sql);
                }

                tdengineJdbcTemplate.batchUpdate(sqls.toArray(new String[0]));
                log.debug("成功批量持久化 {} 条实时数据到 TDengine", list.size());
            } catch (Exception e) {
                log.error("批量持久化数据到 TDengine 失败", e);
                for (RealtimeData data : list) {
                    redisTemplate.opsForList().rightPush(RedisKeys.REALTIME_DATA_QUEUE, data);
                }
            }
        }
    }
}

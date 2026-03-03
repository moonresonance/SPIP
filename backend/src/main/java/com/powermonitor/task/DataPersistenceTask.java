package com.powermonitor.task;

import com.powermonitor.common.RedisKeys;
import com.powermonitor.entity.RealtimeData;
import com.powermonitor.mapper.RealtimeDataMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 实时数据持久化任务
 * 从 Redis 队列中弹出由于前端高频产生的模拟数据，然后批量写入 MySQL，不阻塞主应用线程
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataPersistenceTask {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RealtimeDataMapper realtimeDataMapper;

    /**
     * 每 10 秒执行一次，从队列中取走数据做批量插入
     * 使用 @Async 提交到 dbPersistenceExecutor 线程池运行，跟其他任务隔离
     */
    @Async("dbPersistenceExecutor")
    @Scheduled(fixedRate = 10000)
    public void persistRealtimeDataToDB() {
        Long size = redisTemplate.opsForList().size(RedisKeys.REALTIME_DATA_QUEUE);
        if (size == null || size == 0)
            return;

        // 每次最多处理 500 条防止内存爆炸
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
                // 使用 Mapper 提供的批量插入方法（如果没有需要自己实现或用 forEach）
                // MyBatis-Plus BaseMapper 并不直接带有 insertBatchSomeColumn，也可以直接用 foreach
                for (RealtimeData data : list) {
                    realtimeDataMapper.insert(data);
                }
                log.debug("成功批量持久化 {} 条实时数据到 MySQL", list.size());
            } catch (Exception e) {
                log.error("批量持久化数据失败", e);
                // 失败补偿：把取出来的数据偷偷塞回右边
                for (RealtimeData data : list) {
                    redisTemplate.opsForList().rightPush(RedisKeys.REALTIME_DATA_QUEUE, data);
                }
            }
        }
    }
}

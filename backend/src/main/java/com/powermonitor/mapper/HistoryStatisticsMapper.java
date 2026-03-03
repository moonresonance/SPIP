package com.powermonitor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.powermonitor.entity.HistoryStatistics;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 历史统计数据 Mapper
 * 注意：selectTrend 直接从 realtime_data 按粒度聚合，无需 ETL 预处理
 * 自定义 SQL 统一维护在 resources/mapper/HistoryStatisticsMapper.xml
 */
@Mapper
public interface HistoryStatisticsMapper extends BaseMapper<HistoryStatistics> {

    /**
     * 按时间粒度聚合 realtime_data，返回历史统计结果
     *
     * @param deviceId  设备 ID，为 null 时查全部设备
     * @param statType  1=小时  2=天  3=月
     * @param startTime 时间范围起始（可为 null）
     * @param endTime   时间范围结束（可为 null）
     */
    List<HistoryStatistics> selectTrend(@Param("deviceId")  Long deviceId,
                                         @Param("statType")  Integer statType,
                                         @Param("startTime") String startTime,
                                         @Param("endTime")   String endTime);

    /**
     * 统计区间总用电量（kWh），从 realtime_data 聚合
     *
     * @param deviceId  设备 ID，为 null 时统计全部设备
     * @param startTime 时间范围起始（可为 null）
     * @param endTime   时间范围结束（可为 null）
     */
    Double sumEnergy(@Param("deviceId")  Long deviceId,
                     @Param("startTime") String startTime,
                     @Param("endTime")   String endTime);
}

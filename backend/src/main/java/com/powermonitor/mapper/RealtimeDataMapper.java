package com.powermonitor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.powermonitor.entity.RealtimeData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 实时数据 Mapper
 */
@Mapper
public interface RealtimeDataMapper extends BaseMapper<RealtimeData> {

    @Select("""
            SELECT r.*, d.device_name
            FROM realtime_data r
            LEFT JOIN device_info d ON r.device_id = d.id
            WHERE r.device_id = #{deviceId}
            ORDER BY r.collect_time DESC
            LIMIT 1
            """)
    RealtimeData selectLatestByDeviceId(@Param("deviceId") Long deviceId);

    @Select("""
            SELECT r.*, d.device_name
            FROM realtime_data r
            INNER JOIN (
                SELECT device_id, MAX(collect_time) as max_time
                FROM realtime_data
                GROUP BY device_id
            ) t ON r.device_id = t.device_id AND r.collect_time = t.max_time
            LEFT JOIN device_info d ON r.device_id = d.id
            """)
    List<RealtimeData> selectLatestAll();

    @Select("""
            SELECT * FROM realtime_data
            WHERE device_id = #{deviceId}
              AND collect_time >= #{startTime}
              AND collect_time <= #{endTime}
            ORDER BY collect_time ASC
            """)
    List<RealtimeData> selectByDeviceAndTimeRange(@Param("deviceId") Long deviceId,
            @Param("startTime") String startTime,
            @Param("endTime") String endTime);

    @Select("""
            SELECT SUM(positive_energy) FROM realtime_data
            WHERE DATE(collect_time) = CURDATE()
            """)
    Double sumTodayEnergy();
}

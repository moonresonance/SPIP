package com.powermonitor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.powermonitor.entity.AlarmRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 告警记录 Mapper
 * 自定义 SQL 统一维护在 resources/mapper/AlarmRecordMapper.xml
 */
@Mapper
public interface AlarmRecordMapper extends BaseMapper<AlarmRecord> {

    /**
     * 分页查询告警记录（关联设备名称、处理人姓名）
     * 支持 deviceId / status / alarmLevel / startTime / endTime 动态过滤
     */
    IPage<AlarmRecord> selectPageWithDevice(Page<AlarmRecord> page,
            @Param("deviceId")   Long deviceId,
            @Param("status")     Integer status,
            @Param("alarmLevel") Integer alarmLevel,
            @Param("startTime")  String startTime,
            @Param("endTime")    String endTime);

    /** 统计 status=0 未确认的告警数量 */
    Integer countUnhandled();

    /** 今日各告警级别的告警数量 */
    List<Map<String, Object>> countTodayByLevel();
}

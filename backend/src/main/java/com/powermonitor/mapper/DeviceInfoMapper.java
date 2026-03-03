package com.powermonitor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.powermonitor.entity.DeviceInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 设备档案 Mapper
 * 自定义 SQL 统一维护在 resources/mapper/DeviceInfoMapper.xml
 */
@Mapper
public interface DeviceInfoMapper extends BaseMapper<DeviceInfo> {

    /**
     * 查询所有设备（含设备类型名），仅返回 deleted=0 的有效记录
     * 按创建时间倒序
     */
    List<DeviceInfo> selectAllWithType();

    /**
     * 分页查询设备，支持关键词/状态/类型过滤
     * 关联 device_type 获取 type_name 字段
     */
    IPage<DeviceInfo> selectPageWithType(Page<DeviceInfo> page,
            @Param("keyword")      String keyword,
            @Param("status")       Integer status,
            @Param("deviceTypeId") Long deviceTypeId);

    /** 按状态统计设备数量（仅统计 deleted=0 的有效设备） */
    int countByStatus(Integer status);
}

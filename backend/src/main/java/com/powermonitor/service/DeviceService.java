package com.powermonitor.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.powermonitor.entity.DeviceInfo;
import com.powermonitor.entity.DeviceType;

import java.util.List;
import java.util.Map;

/**
 * 设备服务接口
 */
public interface DeviceService {

    /** 分页查询设备 */
    IPage<DeviceInfo> page(long current, long size, String keyword,
                            Integer status, Long deviceTypeId);

    /** 查询所有设备（含类型名） */
    List<DeviceInfo> listAll();

    /** 根据ID查询 */
    DeviceInfo getById(Long id);

    /** 新增设备 */
    void add(DeviceInfo device);

    /** 更新设备 */
    void update(Long id, DeviceInfo device);

    /** 删除设备（逻辑删除） */
    void delete(Long id);

    /** 更新设备状态 */
    void updateStatus(Long id, Integer status);

    /** 各状态设备数量统计 */
    Map<String, Object> statistics();

    /** 设备类型列表 */
    List<DeviceType> listTypes();
}

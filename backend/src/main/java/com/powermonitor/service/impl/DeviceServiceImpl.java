package com.powermonitor.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.powermonitor.entity.DeviceInfo;
import com.powermonitor.entity.DeviceType;
import com.powermonitor.mapper.DeviceInfoMapper;
import com.powermonitor.mapper.DeviceTypeMapper;
import com.powermonitor.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 设备服务实现
 */
@Service
@RequiredArgsConstructor
public class DeviceServiceImpl implements DeviceService {

    private final DeviceInfoMapper deviceInfoMapper;
    private final DeviceTypeMapper deviceTypeMapper;

    @Override
    public IPage<DeviceInfo> page(long current, long size, String keyword,
                                   Integer status, Long deviceTypeId) {
        Page<DeviceInfo> page = new Page<>(current, size);
        return deviceInfoMapper.selectPageWithType(page, keyword, status, deviceTypeId);
    }

    @Override
    public List<DeviceInfo> listAll() {
        return deviceInfoMapper.selectAllWithType();
    }

    @Override
    public DeviceInfo getById(Long id) {
        return deviceInfoMapper.selectById(id);
    }

    @Override
    @Transactional
    public void add(DeviceInfo device) {
        deviceInfoMapper.insert(device);
    }

    @Override
    @Transactional
    public void update(Long id, DeviceInfo device) {
        device.setId(id);
        deviceInfoMapper.updateById(device);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        deviceInfoMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status) {
        DeviceInfo device = new DeviceInfo();
        device.setId(id);
        device.setStatus(status);
        deviceInfoMapper.updateById(device);
    }

    @Override
    public Map<String, Object> statistics() {
        return Map.of(
                "total",        deviceInfoMapper.selectCount(null),
                "running",      deviceInfoMapper.countByStatus(1),
                "maintenance",  deviceInfoMapper.countByStatus(2),
                "fault",        deviceInfoMapper.countByStatus(3),
                "stopped",      deviceInfoMapper.countByStatus(0)
        );
    }

    @Override
    public List<DeviceType> listTypes() {
        return deviceTypeMapper.selectList(null);
    }
}

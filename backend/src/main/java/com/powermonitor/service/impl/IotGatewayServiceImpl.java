package com.powermonitor.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.powermonitor.entity.IotGateway;
import com.powermonitor.mapper.IotGatewayMapper;
import com.powermonitor.service.IotGatewayService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * IoT 网关服务实现
 */
@Service
@RequiredArgsConstructor
public class IotGatewayServiceImpl implements IotGatewayService {

    private final IotGatewayMapper gatewayMapper;

    @Override
    public List<IotGateway> list(String keyword) {
        LambdaQueryWrapper<IotGateway> wrapper = new LambdaQueryWrapper<IotGateway>()
                .eq(IotGateway::getDeleted, 0)
                .orderByAsc(IotGateway::getId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w
                    .like(IotGateway::getGatewayName, keyword)
                    .or().like(IotGateway::getGatewayCode, keyword)
                    .or().like(IotGateway::getIpAddress, keyword));
        }
        return gatewayMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public void add(IotGateway gateway) {
        gatewayMapper.insert(gateway);
    }

    @Override
    @Transactional
    public void update(Long id, IotGateway gateway) {
        gateway.setId(id);
        gatewayMapper.updateById(gateway);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        gatewayMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void toggleStatus(Long id, Integer status) {
        IotGateway gateway = new IotGateway();
        gateway.setId(id);
        gateway.setStatus(status);
        if (status == 1) gateway.setLastHeartbeat(LocalDateTime.now());
        gatewayMapper.updateById(gateway);
    }
}

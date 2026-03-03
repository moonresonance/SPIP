package com.powermonitor.service;

import com.powermonitor.entity.IotGateway;

import java.util.List;

/**
 * IoT 网关服务接口
 */
public interface IotGatewayService {

    /** 查询网关列表（支持关键字） */
    List<IotGateway> list(String keyword);

    /** 新增网关 */
    void add(IotGateway gateway);

    /** 更新网关 */
    void update(Long id, IotGateway gateway);

    /** 删除网关 */
    void delete(Long id);

    /** 切换在线状态 */
    void toggleStatus(Long id, Integer status);
}

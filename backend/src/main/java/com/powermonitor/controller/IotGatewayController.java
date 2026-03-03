package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.entity.IotGateway;
import com.powermonitor.service.IotGatewayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * IoT 网关管理控制器
 * 仅负责参数接收和响应封装，业务逻辑委托给 IotGatewayService
 */
@Tag(name = "IoT 网关", description = "IoT 网关设备管理")
@RestController
@RequestMapping("/api/gateway")
@RequiredArgsConstructor
public class IotGatewayController {

    private final IotGatewayService iotGatewayService;

    @Operation(summary = "查询所有网关（支持关键字过滤）")
    @GetMapping("/list")
    public R<List<IotGateway>> list(@RequestParam(required = false) String keyword) {
        return R.ok(iotGatewayService.list(keyword));
    }

    @Operation(summary = "新增网关")
    @PostMapping
    public R<Void> add(@RequestBody IotGateway gateway) {
        iotGatewayService.add(gateway);
        return R.ok("新增成功", null);
    }

    @Operation(summary = "更新网关")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody IotGateway gateway) {
        iotGatewayService.update(id, gateway);
        return R.ok("更新成功", null);
    }

    @Operation(summary = "删除网关")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        iotGatewayService.delete(id);
        return R.ok("删除成功", null);
    }

    @Operation(summary = "切换在线状态")
    @PutMapping("/{id}/status")
    public R<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        iotGatewayService.toggleStatus(id, status);
        return R.ok(status == 1 ? "已上线" : "已离线", null);
    }
}

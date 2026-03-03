package com.powermonitor.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.powermonitor.common.R;
import com.powermonitor.entity.DeviceInfo;
import com.powermonitor.entity.DeviceType;
import com.powermonitor.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 设备管理控制器
 * 仅负责参数接收、校验和响应封装，业务逻辑委托给 DeviceService
 */
@Tag(name = "设备管理", description = "设备档案CRUD及状态查询")
@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @Operation(summary = "分页查询设备列表")
    @GetMapping("/page")
    public R<IPage<DeviceInfo>> page(
            @Parameter(description = "页码")       @RequestParam(defaultValue = "1")  long current,
            @Parameter(description = "每页大小")   @RequestParam(defaultValue = "10") long size,
            @Parameter(description = "关键词")     @RequestParam(required = false) String  keyword,
            @Parameter(description = "状态")       @RequestParam(required = false) Integer status,
            @Parameter(description = "设备类型ID") @RequestParam(required = false) Long    deviceTypeId) {
        return R.ok(deviceService.page(current, size, keyword, status, deviceTypeId));
    }

    @Operation(summary = "查询所有设备（含类型名）")
    @GetMapping("/list")
    public R<List<DeviceInfo>> list() {
        return R.ok(deviceService.listAll());
    }

    @Operation(summary = "根据ID查询设备详情")
    @GetMapping("/{id}")
    public R<DeviceInfo> getById(@PathVariable Long id) {
        return R.ok(deviceService.getById(id));
    }

    @Operation(summary = "新增设备")
    @PostMapping
    public R<Void> add(@Valid @RequestBody DeviceInfo device) {
        deviceService.add(device);
        return R.ok("新增成功", null);
    }

    @Operation(summary = "更新设备信息")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody DeviceInfo device) {
        deviceService.update(id, device);
        return R.ok("更新成功", null);
    }

    @Operation(summary = "删除设备（逻辑删除）")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return R.ok("删除成功", null);
    }

    @Operation(summary = "更新设备状态")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        deviceService.updateStatus(id, status);
        return R.ok("状态更新成功", null);
    }

    @Operation(summary = "查询各状态设备数量统计")
    @GetMapping("/statistics")
    public R<Map<String, Object>> statistics() {
        return R.ok(deviceService.statistics());
    }

    @Operation(summary = "查询设备类型列表")
    @GetMapping("/types")
    public R<List<DeviceType>> types() {
        return R.ok(deviceService.listTypes());
    }
}

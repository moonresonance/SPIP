package com.powermonitor.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.powermonitor.common.R;
import com.powermonitor.entity.AlarmRecord;
import com.powermonitor.entity.AlarmRule;
import com.powermonitor.service.AlarmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 告警管理控制器
 * 仅负责参数接收、校验和响应封装，业务逻辑委托给 AlarmService
 */
@Tag(name = "告警管理", description = "告警记录查询、确认、处理及规则配置")
@RestController
@RequestMapping("/api/alarm")
@RequiredArgsConstructor
public class AlarmController {

    private final AlarmService alarmService;

    // ==================== 告警记录 ====================

    @Operation(summary = "分页查询告警记录")
    @GetMapping("/records/page")
    public R<IPage<AlarmRecord>> recordPage(
            @RequestParam(defaultValue = "1")  long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long    deviceId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer alarmLevel,
            @RequestParam(required = false) String  startTime,
            @RequestParam(required = false) String  endTime) {
        return R.ok(alarmService.pageRecords(current, size, deviceId, status, alarmLevel, startTime, endTime));
    }

    @Operation(summary = "未处理告警数量")
    @GetMapping("/records/unhandled-count")
    public R<Integer> unhandledCount() {
        return R.ok(alarmService.countUnhandled());
    }

    @Operation(summary = "今日各级别告警统计")
    @GetMapping("/records/today-stats")
    public R<List<Map<String, Object>>> todayStats() {
        return R.ok(alarmService.countTodayByLevel());
    }

    @Operation(summary = "确认告警")
    @PutMapping("/records/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id) {
        alarmService.confirm(id);
        return R.ok("已确认", null);
    }

    @Operation(summary = "处理告警")
    @PutMapping("/records/{id}/handle")
    public R<Void> handle(@PathVariable Long id,
            @RequestParam String handleNote,
            @RequestParam Long handlerId) {
        alarmService.handle(id, handleNote, handlerId);
        return R.ok("处理成功", null);
    }

    @Operation(summary = "关闭告警")
    @PutMapping("/records/{id}/close")
    public R<Void> close(@PathVariable Long id) {
        alarmService.close(id);
        return R.ok("已关闭", null);
    }

    // ==================== 告警规则 ====================

    @Operation(summary = "查询所有告警规则")
    @GetMapping("/rules")
    public R<List<AlarmRule>> rules() {
        return R.ok(alarmService.listRules());
    }

    @Operation(summary = "新增告警规则")
    @PostMapping("/rules")
    public R<Void> addRule(@Valid @RequestBody AlarmRule rule) {
        alarmService.addRule(rule);
        return R.ok("新增成功", null);
    }

    @Operation(summary = "更新告警规则")
    @PutMapping("/rules/{id}")
    public R<Void> updateRule(@PathVariable Long id, @Valid @RequestBody AlarmRule rule) {
        alarmService.updateRule(id, rule);
        return R.ok("更新成功", null);
    }

    @Operation(summary = "删除告警规则")
    @DeleteMapping("/rules/{id}")
    public R<Void> deleteRule(@PathVariable Long id) {
        alarmService.deleteRule(id);
        return R.ok("删除成功", null);
    }

    @Operation(summary = "启用/禁用告警规则")
    @PutMapping("/rules/{id}/toggle")
    public R<Void> toggleRule(@PathVariable Long id, @RequestParam Integer enabled) {
        alarmService.toggleRule(id, enabled);
        return R.ok(enabled == 1 ? "已启用" : "已禁用", null);
    }
}

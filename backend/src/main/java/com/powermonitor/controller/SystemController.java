package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.entity.SysUser;
import com.powermonitor.service.SystemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统管理控制器（用户管理）
 * 仅负责参数接收和响应封装，业务逻辑委托给 SystemService
 */
@Tag(name = "系统管理", description = "用户增删改查")
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;

    @Operation(summary = "获取所有用户列表")
    @GetMapping("/users")
    public R<List<SysUser>> listUsers() {
        return R.ok(systemService.listUsers());
    }

    @Operation(summary = "根据ID获取用户")
    @GetMapping("/users/{id}")
    public R<SysUser> getUserById(@PathVariable Long id) {
        return R.ok(systemService.getUserById(id));
    }

    @Operation(summary = "新增用户")
    @PostMapping("/users")
    public R<Void> addUser(@RequestBody SysUser user) {
        systemService.addUser(user);
        return R.ok("新增成功", null);
    }

    @Operation(summary = "更新用户信息")
    @PutMapping("/users/{id}")
    public R<Void> updateUser(@PathVariable Long id, @RequestBody SysUser user) {
        systemService.updateUser(id, user);
        return R.ok("更新成功", null);
    }

    @Operation(summary = "删除用户（逻辑删除）")
    @DeleteMapping("/users/{id}")
    public R<Void> deleteUser(@PathVariable Long id) {
        systemService.deleteUser(id);
        return R.ok("删除成功", null);
    }

    @Operation(summary = "重置用户密码为 admin123")
    @PutMapping("/users/{id}/reset-password")
    public R<Void> resetPassword(@PathVariable Long id) {
        systemService.resetPassword(id);
        return R.ok("密码已重置为 admin123", null);
    }
}

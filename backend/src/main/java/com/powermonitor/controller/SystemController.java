package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.entity.SysRole;
import com.powermonitor.entity.SysUser;
import com.powermonitor.service.SystemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

/**
 * 系统管理控制器（用户管理 + 角色管理）
 */
@Tag(name = "系统管理", description = "用户/角色增删改查")
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;
    private final DataSource dataSource; // 注入默认的 MySQL 数据源

    private JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    // ─── 用户管理 ───────────────────────────────────────────────────────────────

    @Operation(summary = "获取所有用户列表（含角色信息）")
    @GetMapping("/users")
    public R<List<Map<String, Object>>> listUsers() {
        String sql = "SELECT u.id, u.username, u.real_name, u.email, u.phone, u.status," +
                " u.last_login, GROUP_CONCAT(r.role_name) AS roles," +
                " GROUP_CONCAT(r.id) AS roleIds" +
                " FROM sys_user u" +
                " LEFT JOIN sys_user_role ur ON ur.user_id = u.id" +
                " LEFT JOIN sys_role r ON r.id = ur.role_id AND r.deleted = 0" +
                " WHERE u.deleted = 0 GROUP BY u.id ORDER BY u.id";
        return R.ok(jdbcTemplate.queryForList(sql));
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

    @Operation(summary = "为用户分配角色")
    @PutMapping("/users/{id}/roles")
    public R<Void> assignRoles(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        List<Long> roleIds = body.get("roleIds");
        // 先清旧关联再插入
        jdbcTemplate.update("DELETE FROM sys_user_role WHERE user_id = ?", id);
        if (roleIds != null) {
            for (Long roleId : roleIds) {
                jdbcTemplate.update("INSERT INTO sys_user_role(user_id, role_id) VALUES(?,?)", id, roleId);
            }
        }
        return R.ok("角色分配成功", null);
    }

    // ─── 角色管理 ───────────────────────────────────────────────────────────────

    @Operation(summary = "获取所有角色列表")
    @GetMapping("/roles")
    public R<List<Map<String, Object>>> listRoles() {
        String sql = "SELECT r.*, COUNT(ur.user_id) AS userCount" +
                " FROM sys_role r" +
                " LEFT JOIN sys_user_role ur ON ur.role_id = r.id" +
                " WHERE r.deleted = 0 GROUP BY r.id ORDER BY r.id";
        return R.ok(jdbcTemplate.queryForList(sql));
    }

    @Operation(summary = "新增角色")
    @PostMapping("/roles")
    public R<Void> addRole(@RequestBody SysRole role) {
        jdbcTemplate.update(
                "INSERT INTO sys_role(role_code, role_name, description) VALUES(?,?,?)",
                role.getRoleCode(), role.getRoleName(), role.getDescription());
        return R.ok("角色创建成功", null);
    }

    @Operation(summary = "更新角色信息")
    @PutMapping("/roles/{id}")
    public R<Void> updateRole(@PathVariable Long id, @RequestBody SysRole role) {
        jdbcTemplate.update(
                "UPDATE sys_role SET role_code=?, role_name=?, description=? WHERE id=?",
                role.getRoleCode(), role.getRoleName(), role.getDescription(), id);
        return R.ok("更新成功", null);
    }

    @Operation(summary = "删除角色（逻辑删除）")
    @DeleteMapping("/roles/{id}")
    public R<Void> deleteRole(@PathVariable Long id) {
        jdbcTemplate.update("UPDATE sys_role SET deleted=1 WHERE id=?", id);
        return R.ok("删除成功", null);
    }
}

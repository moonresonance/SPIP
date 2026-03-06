package com.powermonitor.controller;

import com.powermonitor.common.R;
import com.powermonitor.dto.LoginDTO;
import com.powermonitor.entity.SysUser;
import com.powermonitor.mapper.SysUserMapper;
import com.powermonitor.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器
 */
@Tag(name = "认证接口", description = "登录/登出/刷新Token")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserMapper userMapper;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public R<Map<String, Object>> login(@Valid @RequestBody LoginDTO dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
        String username = authentication.getName();
        SysUser user = userMapper.findByUsername(username);
        String token = jwtUtil.generateToken(username, user.getId());

        Map<String, Object> result = new HashMap<>();
        // 从 sys_user_role + sys_role 表获取用户角色码
        String roleCode = userMapper.findRoleCodeByUserId(user.getId());
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", roleCode != null ? roleCode : "READONLY");
        return R.ok("登录成功", result);
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/info")
    public R<SysUser> getUserInfo(Authentication authentication) {
        SysUser user = userMapper.findByUsername(authentication.getName());
        user.setPassword(null);
        return R.ok(user);
    }
}

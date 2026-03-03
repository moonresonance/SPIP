package com.powermonitor.service;

import com.powermonitor.entity.SysUser;

import java.util.List;

/**
 * 系统管理服务接口（用户管理）
 */
public interface SystemService {

    /** 获取所有用户（密码已屏蔽） */
    List<SysUser> listUsers();

    /** 根据ID获取用户 */
    SysUser getUserById(Long id);

    /** 新增用户（密码加密） */
    void addUser(SysUser user);

    /** 更新用户（密码可选加密） */
    void updateUser(Long id, SysUser user);

    /** 删除用户（逻辑删除） */
    void deleteUser(Long id);

    /** 重置密码为 admin123 */
    void resetPassword(Long id);
}

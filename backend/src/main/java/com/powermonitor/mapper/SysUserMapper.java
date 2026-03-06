package com.powermonitor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.powermonitor.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户 Mapper
 * 自定义 SQL 统一维护在 resources/mapper/SysUserMapper.xml
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 按用户名查询有效用户（deleted=0）
     * 用于登录鉴权
     */
    SysUser findByUsername(@Param("username") String username);

    /**
     * 查询用户的角色 roleCode（取第一个角色）
     */
    String findRoleCodeByUserId(@Param("userId") Long userId);
}

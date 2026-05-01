package com.example.aicodehubbackend.user.mapper;

import com.example.aicodehubbackend.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysUserMapper {

    SysUser selectById(@Param("id") Long id);

    SysUser selectByUsername(@Param("username") String username);

    SysUser selectByEmail(@Param("email") String email);

    SysUser selectByUsernameOrEmail(@Param("account") String account);

    int insert(SysUser user);
}

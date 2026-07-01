package com.hmdp.service;

import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;

/**
 * 用户服务接口 - 短信登录模块
 * 核心功能：
 * 1. 发送短信验证码（模拟）
 * 2. 手机号+验证码登录（基于Redis共享Session）
 * 3. 用户信息查询与脱敏
 */
public interface IUserService {
    /**
     * 发送短信验证码
     * @param phone 手机号
     * @return 发送结果
     */
    Result sendCode(String phone);

    /**
     * 登录（手机号 + 验证码）
     * @param loginForm 登录表单
     * @return 登录结果（含Token）
     */
    Result login(com.hmdp.dto.LoginFormDTO loginForm);

    /**
     * 查询当前登录用户信息
     */
    Result me();

    /**
     * 根据ID查询用户（脱敏）
     */
    UserDTO queryById(Long userId);

    Result sign();

    Result signStatus();
}

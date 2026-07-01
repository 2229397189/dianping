package com.hmdp.controller;

import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.service.IUserService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 用户控制器 - 短信登录模块
 *
 * API列表：
 * POST /user/code     - 发送短信验证码
 * POST /user/login    - 登录（手机号+验证码）
 * GET  /user/me       - 查询当前用户信息
 * POST /user/sign     - 用户签到
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private IUserService userService;

    /**
     * 发送验证码
     * @param phone 手机号
     */
    @PostMapping("/code")
    public Result sendCode(@RequestParam("phone") String phone) {
        return userService.sendCode(phone);
    }

    /**
     * 登录接口
     * @param loginForm {phone, code}
     * @return Token（存入Redis Hash）
     */
    @PostMapping("/login")
    public Result login(@RequestBody LoginFormDTO loginForm) {
        return userService.login(loginForm);
    }

    /**
     * 获取当前登录用户信息（脱敏）
     */
    @GetMapping("/me")
    public Result me() {
        return userService.me();
    }

    /**
     * 用户签到（BitMap）
     */
    @PostMapping("/sign")
    public Result sign() {
        return userService.sign();
    }
}

package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.service.ISignService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 签到控制器 - BitMap签到统计 + HyperLogLog UV统计
 *
 * API列表：
 * POST /sign                - 每日签到
 * GET  /sign/status         - 本月签到情况（BitMap位图）
 * GET  /sign/count           - 连续签到天数
 * GET  /sign/statistics/{id} - UV统计（HyperLogLog）
 */
@RestController
@RequestMapping("/sign")
public class SignController {

    @Resource
    private ISignService signService;

    /** 签到 */
    @PostMapping
    public Result sign() {
        return signService.sign();
    }

    /** 本月签到状态位图 */
    @GetMapping("/status")
    public Result signStatus() {
        return signService.signStatus();
    }

    /** 连续签到天数 */
    @GetMapping("/count")
    public Result signCount() {
        int count = signService.signCount();
        return Result.ok(count);
    }

    /** UV独立访客统计 */
    @GetMapping("/statistics/{id}")
    public Result statistics(@PathVariable("id") Long shopId) {
        return signService.statistics(shopId);
    }
}

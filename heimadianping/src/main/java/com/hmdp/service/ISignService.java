package com.hmdp.service;

import com.hmdp.dto.Result;

/**
 * 用户签到服务接口 - BitMap签到统计
 * 核心功能：
 * 1. 每日签到（BitMap按位标记）
 * 2. 连续签到天数统计
 * 3. 本月签到情况查询
 * 4. UV统计（HyperLogLog）
 */
public interface ISignService {
    /** 签到 */
    Result sign();
    /** 查询本月签到状态（BitMap位图） */
    Result signStatus();
    /** 统计连续签到天数 */
    int signCount();
    /** UV统计（HyperLogLog去重计数） */
    Result statistics(Long id);
}

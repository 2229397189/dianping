package com.hmdp.service;

import com.hmdp.dto.Result;
import com.hmdp.entity.Voucher;

/**
 * 优惠券订单服务接口 - 优惠券秒杀模块
 * 核心功能：
 * 1. 秒杀下单（Lua脚本保证原子性：判断库存+扣库存+一人一单）
 * 2. 分布式锁防止超卖
 * 3. 消息队列异步处理（Redis List实现）
 */
public interface IVoucherOrderService {
    /**
     * 秒杀优惠券下单（一人一单 + 防超卖）
     */
    Result seckillVoucher(Long voucherId);

    /**
     * 新增普通优惠券到店铺
     */
    Result addVoucher(Voucher voucher);
}

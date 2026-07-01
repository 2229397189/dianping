package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.entity.Voucher;
import com.hmdp.service.IVoucherOrderService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 优惠券控制器 - 秒杀模块
 *
 * API列表：
 * POST /voucher/{shopId}         - 新增优惠券到店铺
 * POST /voucher/seckill/{id}      - 秒杀下单（Lua脚本+分布式锁）
 * GET  /voucher/list/{shopId}     - 查询店铺的优惠券列表
 */
@RestController
@RequestMapping("/voucher")
public class VoucherController {

    @Resource
    private IVoucherOrderService voucherOrderService;

    /**
     * 新增优惠券（普通券 + 秒杀券）
     * 秒杀券会同时写入 tb_seckill_voucher 表 + Redis库存缓存
     */
    @PostMapping("/{shopId}")
    public Result addVoucher(@PathVariable("shopId") Long shopId, @RequestBody Voucher voucher) {
        voucher.setShopId(shopId);
        return voucherOrderService.addVoucher(voucher);
    }

    /**
     * 秒杀下单（核心高并发场景）
     * Lua脚本保证原子性：
     *   1. 判断库存是否充足
     *   2. 判断是否已购买（一人一单）
     *   3. 扣减库存
     *   4. 记录已购用户
     */
    @PostMapping("/seckill/{id}")
    public Result seckillVoucher(@PathVariable("id") Long voucherId) {
        return voucherOrderService.seckillVoucher(voucherId);
    }
}

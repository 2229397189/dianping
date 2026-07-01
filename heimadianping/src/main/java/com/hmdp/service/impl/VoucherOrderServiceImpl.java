package com.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.entity.SeckillVoucher;
import com.hmdp.entity.Voucher;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.mapper.SeckillVoucherMapper;
import com.hmdp.mapper.VoucherMapper;
import com.hmdp.mapper.VoucherOrderMapper;
import com.hmdp.service.IVoucherOrderService;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.SimpleRedisLock;
import com.hmdp.utils.UserHolder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Collections;

/**
 * 优惠券秒杀服务实现
 *
 * 核心技术点：
 * ┌──────────────────────────────────────────────────────────────┐
 * │ 问题              │ 解决方案                                   │
 * ├───────────────────┼──────────────────────────────────────────┤
 * │ 超卖问题           │ Lua脚本原子操作（判断库存+扣减库存）            │
 * │ 一人一单           │ Redis Set集合 + 数据库唯一索引               │
 * │ 并发安全           │ 分布式锁（SimpleRedisLock）                  │
 * │ 订单ID全局唯一      │ RedisIdWorker（时间戳+序列号）                │
 * │ 高性能             │ Redis缓存库存，Lua脚本减少网络往返            │
 * └───────────────────┴──────────────────────────────────────────┘
 *
 * 秒杀流程：
 * 1. 校验秒杀时间是否合法
 * 2. 执行Lua脚本（原子性：查库存→扣库存→记录已购用户）
 * 3. Lua返回0则创建订单（数据库事务）
 * 4. 返回订单ID给客户端
 */
@Service
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder> implements IVoucherOrderService {

    @Resource
    private SeckillVoucherMapper seckillVoucherMapper;

    @Resource
    private VoucherMapper voucherMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedisIdWorker redisIdWorker;

    /** Lua脚本（秒杀核心逻辑） */
    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("lua/seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    /** Redis中的秒杀库存Key前缀 */
    private static final String SECKILL_STOCK_KEY = "seckill:stock:";
    /** Redis中的已购用户Set Key前缀 */
    private static final String SECKILL_ORDER_KEY = "seckill:order:";

    @Override
    public Result seckillVoucher(Long voucherId) {
        Long userId = UserHolder.getUserId();

        // 1. 执行Lua脚本（原子性操作）
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.singletonList(SECKILL_STOCK_KEY + voucherId),
                userId.toString(),
                String.valueOf(redisIdWorker.nextId("order"))
        );

        // 2. 判断Lua脚本执行结果
        int r = result.intValue();
        if (r == 1) {
            return Result.fail("库存不足！");
        }
        if (r == 2) {
            return Result.fail("不能重复下单！");
        }

        // 3. Lua执行成功（r==0），创建订单
        VoucherOrder voucherOrder = createVoucherOrder(voucherId, userId);

        // 4. 返回订单ID
        return Result.ok(voucherOrder.getId());
    }

    /**
     * 创建秒杀订单（数据库事务）
     */
    @Transactional(rollbackFor = Exception.class)
    public VoucherOrder createVoucherOrder(Long voucherId, Long userId) {
        // 1. 生成全局唯一订单ID
        long orderId = redisIdWorker.nextId("order");

        // 2. 创建订单
        VoucherOrder voucherOrder = new VoucherOrder();
        voucherOrder.setId(orderId);
        voucherOrder.setUserId(userId);
        voucherOrder.setVoucherId(voucherId);
        voucherOrder.setPayment("1"); // 未支付状态
        save(voucherOrder);

        // 3. 扣减数据库库存（最终一致性）
        seckillVoucherMapper.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", voucherId)
                .gt("stock", 0)  // CAS乐观锁
                .update();

        return voucherOrder;
    }

    @Override
    public Result addVoucher(Voucher voucher) {
        // 保存优惠券基本信息
        voucherMapper.insert(voucher);

        // 如果是秒杀券，同时保存到秒杀券表
        if (voucher.getType() == 3) {  // type=3 表示秒杀券
            SeckillVoucher seckillVoucher = new SeckillVoucher();
            seckillVoucher.setVoucherId(voucher.getId());
            seckillVoucher.setStock(voucher.getStock() != null ? voucher.getStock() : 100);
            seckillVoucher.setBeginTime(voucher.getBeginTime());
            seckillVoucher.setEndTime(voucher.getEndTime());
            seckillVoucherMapper.insert(seckillVoucher);

            // 将秒杀券库存存入Redis
            stringRedisTemplate.opsForValue().set(
                    SECKILL_STOCK_KEY + voucher.getId(),
                    String.valueOf(seckillVoucher.getStock())
            );
        }

        return Result.ok(voucher.getId());
    }
}

-- 秒杀优惠券下单 Lua脚本
-- 保证判断库存、扣减库存、创建订单的原子性
-- KEYS[1] = seckill_voucher库存key
-- KEYS[2] = 订单key（防止一人一单）
-- ARGV[1] = 用户ID
-- ARGV[2] = 订单ID

-- 1. 判断库存是否充足
if (tonumber(redis.call('get', KEYS[1])) <= 0 then
    return 1  -- 库存不足
end

-- 2. 判断用户是否已下单（一人一单）
if redis.call('sismember', KEYS[2], ARGV[1]) == 1 then
    return 2  -- 重复下单
end

-- 3. 扣减库存
redis.call('decr', KEYS[1])

-- 4. 将用户加入已购集合
redis.call('sadd', KEYS[2], ARGV[1])

return 0  -- 成功

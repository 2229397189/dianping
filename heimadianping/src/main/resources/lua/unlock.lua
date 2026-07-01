-- 分布式锁释放脚本（保证原子性：只有自己的锁才能释放）
-- KEYS[1] = lock key
-- ARGV[1] = 当前线程标识

if redis.call('get', KEYS[1]) == ARGV[1] then
    return redis.call('del', KEYS[1])
else
    return 0
end

package com.hmdp.utils;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 全局ID生成器 - 基于Redis自增策略
 * 格式: 时间戳(31位) + 序列号(32位)
 *
 * 解决问题：数据库自增ID可预测、分布式环境下ID冲突
 */
@Component
public class RedisIdWorker {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 业务前缀：不同业务使用不同key
     */
    private static final String BEGIN_TIMESTAMP = "2024-01-01T00:00:00";
    private static final int COUNT_BITS = 32;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy:MM:dd");

    /**
     * 生成全局唯一ID
     * @param keyPrefix 业务前缀（如 order:, voucher:）
     * @return 唯一ID (long类型)
     */
    public long nextId(String keyPrefix) {
        // 1. 生成时间戳
        LocalDateTime now = LocalDateTime.now();
        long timestamp = now.toEpochSecond(java.time.ZoneOffset.UTC)
                - LocalDateTime.parse(BEGIN_TIMESTAMP).toEpochSecond(java.time.ZoneOffset.UTC);
        timestamp = timestamp << COUNT_BITS;

        // 2. 生成序列号（按天递增）
        String dateStr = now.format(FORMATTER);
        Long increment = stringRedisTemplate.opsForValue()
                .increment("icr:" + keyPrefix + ":" + dateStr);

        // 3. 拼接并返回
        return timestamp | increment;
    }
}

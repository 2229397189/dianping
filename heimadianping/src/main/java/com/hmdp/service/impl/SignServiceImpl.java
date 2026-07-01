package com.hmdp.service.impl;

import com.hmdp.dto.Result;
import com.hmdp.utils.UserHolder;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 用户签到服务实现（基于Redis BitMap）
 *
 * BitMap数据结构设计：
 * ┌──────────────────────────────────────────────────────────┐
 * │ Key: sign:{userId}:{yyyyMM}                              │
 * │ Value: BitMap（每一位代表一天，offset=日期-1）              │
 * │                                                          │
 * │ 例：2024年1月15日签到 → SETBIT sign:1001:202401 14 1     │
 * │ offset从0开始，所以15号对应offset=14                       │
 * │                                                          │
 * │ 连续签到计算：BITFIELD获取最近N天的bit值，从后向前找第一个0  │
 * └──────────────────────────────────────────────────────────┘
 *
 * HyperLogLog UV统计：
 * ┌──────────────────────────────────────────────────────────┐
 * │ Key: uv:{shopId}:{yyyyMMDD}                              │
 * │ PFADD: 去重添加访问用户                                    │
 * │ PFCOUNT: 统计UV数量（误差率约0.81%）                        │
 * │ PFMERGE: 合并多天UV                                       │
 * └──────────────────────────────────────────────────────────┘
 */
@Service
public class SignServiceImpl implements ISignService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final String SIGN_PREFIX = "sign:";
    private static final String UV_PREFIX = "uv:";

    @Override
    public Result sign() {
        Long userId = UserHolder.getUserId();
        LocalDate now = LocalDate.now();

        // 构建BitMap Key
        String key = SIGN_PREFIX + userId + ":" + now.format(FORMATTER);

        // 计算当天的offset（月份的第几天-1）
        int dayOfMonth = now.getDayOfMonth();
        int offset = dayOfMonth - 1;

        // SETBIT 设置签到（1=已签到，0=未签到）
        stringRedisTemplate.opsForValue().setBit(key, offset, true);

        return Result.ok("签到成功");
    }

    @Override
    public Result signStatus() {
        Long userId = UserHolder.getUserId();
        LocalDate now = LocalDate.now();
        String key = SIGN_PREFIX + userId + ":" + now.format(FORMATTER);

        // BITFIELD 获取本月的所有签到状态（最多31天）
        int dayOfMonth = now.getDayOfMonth();
        List<Long> result = stringRedisTemplate.opsForValue()
                .bitField(key,
                        BitFieldSubCommands.create()
                                .get(BitFieldSubCommands.BitFieldType.unsigned(dayOfMonth))
                                .valueAt(0)
                );

        if (result == null || result.isEmpty()) {
            return Result.ok(0);
        }

        // 解析签到结果（二进制转十进制）
        long num = result.get(0);
        List<Boolean> statusList = new java.util.ArrayList<>();
        for (int i = dayOfMonth; i > 0; i--) {
            statusList.add((num & 1) == 1);
            num >>>= 1;
        }

        return Result.ok(statusList);
    }

    /**
     * 统计连续签到天数
     * 思路：从今天开始往前遍历，找到第一个未签到的位置
     */
    @Override
    public int signCount() {
        Long userId = UserHolder.getUserId();
        LocalDate now = LocalDate.now();
        String key = SIGN_PREFIX + userId + ":" + now.format(FORMATTER);

        int dayOfMonth = now.getDayOfMonth();
        List<Long> result = stringRedisTemplate.opsForValue()
                .bitField(key,
                        BitFieldSubCommands.create()
                                .get(BitFieldSubCommands.BitFieldType.unsigned(dayOfMonth))
                                .valueAt(0)
                );

        if (result == null || result.isEmpty()) return 0;

        long num = result.get(0);
        int count = 0;
        while ((num & 1) == 1) {  // 从最后一位开始检查
            count++;
            num >>>= 1;
        }
        return count;
    }

    /**
     * UV统计（HyperLogLog）
     * 用于统计商铺/页面的独立访客数
     */
    @Override
    public Result statistics(Long shopId) {
        Long userId = UserHolder.getUserId();
        LocalDate now = LocalDate.now();
        String key = UV_PREFIX + shopId + ":" + now.toString();

        // PFADD 去重添加用户ID
        stringRedisTemplate.opsForHyperLogLog().add(key, userId.toString());

        // PFCOUNT 获取UV总数
        Long count = stringRedisTemplate.opsForHyperLogLog().size(key);

        return Result.ok(count);
    }
}

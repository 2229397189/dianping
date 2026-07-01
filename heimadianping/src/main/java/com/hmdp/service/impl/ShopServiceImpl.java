package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.hmdp.utils.RedisIdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 商户服务实现 - 完整的Redis缓存策略
 *
 * 缓存问题及解决方案：
 * ┌─────────────┬──────────────────────────────────────────────────┐
 * │ 问题         │ 解决方案                                          │
 * ├─────────────┼──────────────────────────────────────────────────┤
 * │ 缓存穿透      │ 缓存空值 + 布隆过滤器（此处采用空值缓存）              │
 * │ 缓存击穿(热点) │ 互斥锁 或 逻辑过期（此处两种都实现）                  │
 * │ 缓存雪崩      │ 随机TTL + 多级缓存                                 │
 * │ 数据一致性     │ Cache Aside: 先更新DB，再删除缓存                   │
 * └─────────────┴──────────────────────────────────────────────────┘
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    /** 缓存前缀 */
    private static final String SHOP_CACHE_PREFIX = "cache:shop:";
    /** 空值标记 */
    private static final String NULL_MARKER = "";
    /** 锁前缀 */
    private static final String LOCK_PREFIX = "lock:shop:";
    /** 逻辑过期时间（分钟） */
    private static final long LOGICAL_EXPIRE_MINUTES = 20L;

    @Override
    public Result queryById(Long id) {
        // ===== 方案一：互斥锁解决缓存击穿 =====
        Shop shop = queryWithMutex(id);
        if (shop == null) {
            return Result.fail("店铺不存在");
        }
        return Result.ok(shop);

        // ===== 方案二：逻辑过期解决缓存击穿（二选一） =====
        // Shop shop = queryWithLogicalExpire(id);
        // return Result.ok(shop);
    }

    /**
     * 互斥锁方式解决缓存击穿
     * 流程：查缓存 → 未命中 → 获取锁 → 查DB → 写缓存 → 释放锁
     */
    private Shop queryWithMutex(Long id) {
        String key = SHOP_CACHE_PREFIX + id;

        // 1. 从Redis查询缓存
        String json = stringRedisTemplate.opsForValue().get(key);

        // 2. 命中缓存，直接返回
        if (StrUtil.isNotBlank(json)) {
            try {
                return MAPPER.readValue(json, Shop.class);
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }

        // 3. 判断是否为空值（缓存穿透防护）
        if (NULL_MARKER.equals(json)) {
            return null;  // 返回null表示不存在
        }

        // 4. 未命中，尝试获取互斥锁
        String lockKey = LOCK_PREFIX + id;
        Shop shop = null;
        try {
            boolean isLock = tryLock(lockKey);
            if (!isLock) {
                // 获取锁失败，休眠后重试（自旋）
                Thread.sleep(50);
                return queryWithMutex(id);  // 递归重试
            }

            // 5. 获取锁成功，再次检查缓存（双重检查）
            json = stringRedisTemplate.opsForValue().get(key);
            if (StrUtil.isNotBlank(json)) {
                return MAPPER.readValue(json, Shop.class);
            }

            // 6. 查询数据库
            shop = getById(id);
            if (shop == null) {
                // 数据库也不存在，写入空值防止穿透（TTL=2分钟）
                stringRedisTemplate.opsForValue().set(key, NULL_MARKER, 2, TimeUnit.MINUTES);
                return null;
            }

            // 7. 存入缓存（随机TTL防止雪崩）
            stringRedisTemplate.opsForValue().set(key,
                    MAPPER.writeValueAsString(shop),
                    Duration.ofMinutes(30 + new Random().nextInt(5)));
        } catch (Exception e) {
            throw new RuntimeException("店铺查询失败", e);
        } finally {
            // 8. 释放锁
            unlock(lockKey);
        }
        return shop;
    }

    /**
     * 逻辑过期方式解决缓存击穿（高并发场景推荐）
     * 特点：不设真正的TTL，数据"永不过期"，但字段中有逻辑过期时间
     * 过期时异步重建缓存，旧数据可继续使用
     */
    private Shop queryWithLogicalExpire(Long id) {
        String key = SHOP_CACHE_PREFIX + id;

        // 1. 从Redis查询
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }

        // 2. 反序列化（包含逻辑过期时间）
        RedisData redisData;
        try {
            redisData = MAPPER.readValue(json, RedisData.class);
        } catch (Exception e) {
            return null;
        }

        // 3. 判断是否逻辑过期
        Shop shop = BeanUtil.toBean(redisData.getData(), Shop.class);
        LocalDateTime expireTime = redisData.getExpireTime();
        if (expireTime.isAfter(LocalDateTime.now())) {
            // 未过期，直接返回
            return shop;
        }

        // 4. 已过期，尝试获取锁进行缓存重建
        String lockKey = LOCK_PREFIX + id;
        boolean isLock = tryLock(lockKey);
        if (isLock) {
            // 获取锁成功，开启异步线程重建缓存
            CACHE_REBUILD_EXECUTOR.submit(() -> {
                try {
                    this.rebuildCache(id, 30L);  // 重建缓存
                } catch (Exception e) {
                    log.error("缓存重建失败", e);
                } finally {
                    unlock(lockKey);
                }
            });
        }

        // 5. 无论是否获取锁成功，都返回旧数据（逻辑过期的核心优势）
        return shop;
    }

    @Override
    @Transactional
    public Result update(Shop shop) {
        Long id = shop.getId();
        if (id == null) {
            return Result.fail("店铺ID不能为空");
        }

        // 1. 更新数据库
        updateById(shop);

        // 2. 删除缓存（Cache Aside模式：先更新DB再删缓存）
        stringRedisTemplate.delete(SHOP_CACHE_PREFIX + id);

        return Result.ok();
    }

    @Override
    public Result saveShop(Shop shop) {
        save(shop);
        return Result.ok(shop.getId());
    }

    @Override
    public Result queryShopByTypeId(Integer typeId, Integer current, Integer x, Integer y) {
        Page<Shop> page = query()
                .eq(typeId != null, "type_id", typeId)
                .page(new Page<>(current, 10));
        return Result.ok(page);
    }

    @Override
    public Result list(String typeId, Integer current) {
        Page<Shop> page = query()
                .eq(StrUtil.isNotBlank(typeId), "type_id", typeId)
                .page(new Page<>(current, 10));
        return Result.ok(page);
    }

    /**
     * 查询附近商铺（Redis GEO）
     * 使用 GEOSEARCH 命令根据经纬度查找指定范围内的商铺
     */
    @Override
    public Result queryNearby(double x, double y) {
        // 1. 构建查询范围（5km内）
        Circle circle = new Circle(y, x, new Distance(5000));

        // 2. 执行GEO查询
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo()
                .search(
                        "shop:geo",
                        GeoReference.fromCoordinate(y, x),
                        new Distance(5000),
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                                .includeDistance()
                                .limit(20)
                                .sortAscending()
                );

        // 3. 解析结果
        if (results == null) {
            return Result.ok(Collections.emptyList());
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : results) {
            String shopIdStr = result.getContent().getName();
            Double distance = result.getDistance().getValue();
            Map<String, Object> map = new HashMap<>();
            map.put("shopId", Long.parseLong(shopIdStr));
            map.put("distance", distance);
            list.add(map);
        }

        return Result.ok(list);
    }

    // ==================== 工具方法 ====================

    private boolean tryLock(String key) {
        Boolean flag = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(flag);
    }

    private void unlock(String key) {
        stringRedisTemplate.delete(key);
    }

    /**
     * 异步重建缓存
     */
    public void rebuildCache(Long id, long expireMinutes) throws JsonProcessingException {
        Shop shop = getById(id);
        RedisData redisData = new RedisData();
        redisData.setData(shop);
        redisData.setExpireTime(LocalDateTime.now().plusMinutes(expireMinutes));
        stringRedisTemplate.opsForValue().set(
                SHOP_CACHE_PREFIX + id,
                MAPPER.writeValueAsString(redisData)
        );
    }

    /**
 * 逻辑过期数据包装类
 */
    static class RedisData {
        private Object data;
        private LocalDateTime expireTime;

        public Object getData() { return data; }
        public void setData(Object data) { this.data = data; }
        public LocalDateTime getExpireTime() { return expireTime; }
        public void setExpireTime(LocalDateTime expireTime) { this.expireTime = expireTime; }
    }
}

package com.hmdp.service;

import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;

import java.util.List;

/**
 * 商户服务接口 - 商户查询缓存模块
 * 核心功能：
 * 1. 商户详情查询（多级缓存策略：穿透防护、击穿防护-逻辑过期、雪崩防护）
 * 2. 商户列表按类型查询
 * 3. 新增商户
 * 4. 更新商户信息（Cache Aside模式：先更DB再删缓存）
 * 5. 附近商户查询（Redis GEO）
 */
public interface IShopService {
    /**
     * 根据ID查询商铺（带完整缓存策略）
     */
    Result queryById(Long id);

    /**
     * 新增商铺
     */
    Result saveShop(Shop shop);

    /**
     * 更新商铺信息（Cache Aside）
     */
    Result update(Shop shop);

    /**
     * 按类型查询商铺列表
     */
    Result queryShopByTypeId(Integer typeId, Integer current, Integer x, Integer y);

    /**
     * 查询商铺列表（带缓存）
     */
    Result list(String typeId, Integer current);

    /**
     * 查询附近商铺（GEO）
     */
    Result queryNearby(double x, double y);
}

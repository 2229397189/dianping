package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.entity.ShopType;
import com.hmdp.service.IShopService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 商户控制器 - 商户查询缓存模块
 *
 * API列表：
 * GET  /shop/{id}              - 查询商铺详情（带缓存策略：穿透/击穿/雪崩防护）
 * PUT  /shop                   - 更新商铺信息（Cache Aside模式）
 * POST /shop                   - 新增商铺
 * GET  /shop/list              - 分页查询商铺列表
 * GET  /shop/of/type           - 按类型分页查询
 * GET  /shop/of/typeGeo        - 按类型+坐标查询附近商铺
 * GET  /shop-types             - 查询所有店铺类型
 * GET  /shop/nearby            - GEO查询附近商铺
 */
@RestController
@RequestMapping("/shop")
public class ShopController {

    @Resource
    private IShopService shopService;

    /**
     * 根据ID查询商铺（多级缓存策略）
     * 缓存穿透 → 空值缓存
     * 缓存击穿 → 互斥锁 / 逻辑过期
     * 缓存雪崩 → 随机TTL
     */
    @GetMapping("/{id}")
    public Result queryShopById(@PathVariable("id") Long id) {
        return shopService.queryById(id);
    }

    /**
     * 更新商铺信息（Cache Aside: 先更新DB再删除缓存）
     */
    @PutMapping
    public Result updateShop(@RequestBody Shop shop) {
        return shopService.update(shop);
    }

    /**
     * 新增商铺
     */
    @PostMapping
    public Result saveShop(@RequestBody Shop shop) {
        return shopService.saveShop(shop);
    }

    /**
     * 分页查询商铺列表
     */
    @GetMapping("/list")
    public Result list(
            @RequestParam(value = "typeId", required = false) String typeId,
            @RequestParam(value = "current", defaultValue = "1") Integer current) {
        return shopService.list(typeId, current);
    }

    /**
     * 按类型分页查询商铺
     */
    @GetMapping("/of/type")
    public Result queryShopByType(
            @RequestParam("typeId") Integer typeId,
            @RequestParam(value = "current", defaultValue = "1") Integer current,
            @RequestParam(value = "x", required = false) Integer x,
            @RequestParam(value = "y", required = false) Integer y) {
        return shopService.queryShopByTypeId(typeId, current, x, y);
    }

    /**
     * GEO查询附近商铺（5km内）
     */
    @GetMapping("/nearby")
    public Result queryNearby(
            @RequestParam("x") double x,
            @RequestParam("y") double y) {
        return shopService.queryNearby(x, y);
    }
}

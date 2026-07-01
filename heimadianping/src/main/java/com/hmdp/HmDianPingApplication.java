package com.hmdp;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 黑马点评 - 主启动类
 * 功能模块：
 * 1. 短信登录（Redis共享Session）
 * 2. 商户查询缓存（穿透/击穿/雪崩防护）
 * 3. 优惠券秒杀（Lua脚本 + 分布式锁）
 * 4. 达人探店（博客发布与查看）
 * 5. 点赞排行榜（SortedSet）
 * 6. 好友关注（Set集合 + Feed流）
 * 7. 附近商户（GEO）
 * 8. 用户签到（BitMap）
 * 9. UV统计（HyperLogLog）
 */
@MapperScan("com.hmdp.mapper")
@SpringBootApplication
public class HmDianPingApplication {
    public static void main(String[] args) {
        SpringApplication.run(HmDianPingApplication.class, args);
    }
}

package com.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.entity.Follow;
import com.hmdp.mapper.FollowMapper;
import com.hmdp.service.IFollowService;
import com.hmdp.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Set;

/**
 * 关注服务实现（基于Redis Set）
 *
 * Redis数据结构设计：
 * ┌──────────────────────────────────────────────────────┐
 * │ follows:{userId}    → Set(关注的用户ID集合)            │
 * │ fans:{userId}       → Set(粉丝的用户ID集合)             │
 * │                                                    │
 * │ SINTER follows:A follows:B → A和B的共同关注          │
 * └──────────────────────────────────────────────────────┘
 *
 * Feed流方案选择：
 * - 推模式（FanOut）：发布时写入所有粉丝的收件箱，读时快但写时慢
 * - 拉模式（Pull）：读时从关注列表拉取，写时快但读时慢
 * - 推拉混合：大V用拉模式，普通人用推模式
 * 本项目采用推模式 + Scroll滚动分页读取
 */
@Service
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements IFollowService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final String FOLLOWS_PREFIX = "follows:";
    private static final String FANS_PREFIX = "fans:";

    @Override
    public Result follow(Long followUserId, Boolean isFollow) {
        Long userId = UserHolder.getUserId();
        String key = FOLLOWS_PREFIX + userId;
        String fanKey = FANS_PREFIX + followUserId;

        if (Boolean.TRUE.equals(isFollow)) {
            // 关注：写入Redis Set + 写入数据库
            boolean isSuccess = Boolean.TRUE.equals(stringRedisTemplate.opsForSet().add(key, followUserId.toString()));
            stringRedisTemplate.opsForSet().add(fanKey, userId.toString());

            if (isSuccess) {
                Follow follow = new Follow();
                follow.setUserId(userId);
                follow.setFollowUserId(followUserId);
                save(follow);
            }
        } else {
            // 取消关注：从Redis Set移除 + 从数据库删除
            stringRedisTemplate.opsForSet().remove(key, followUserId.toString());
            stringRedisTemplate.opsForSet().remove(fanKey, userId.toString());
            boolean removed = remove(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Follow>()
                    .eq(Follow::getUserId, userId)
                    .eq(Follow::getFollowUserId, followUserId));
        }
        return Result.ok();
    }

    @Override
    public Result unfollow(Long followUserId) {
        return follow(followUserId, false);
    }

    @Override
    public Boolean isFollow(Long followUserId) {
        Long userId = UserHolder.getUserId();
        if (userId == null) return false;
        String key = FOLLOWS_PREFIX + userId;
        return Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(key, followUserId.toString()));
    }

    /**
     * 查询共同关注（SINTER求交集）
     * 场景：查看"我和TA都关注了谁"
     */
    @Override
    public Result commonFollows(Long targetUserId) {
        Long userId = UserHolder.getUserId();
        String key1 = FOLLOWS_PREFIX + userId;
        String key2 = FOLLOWS_PREFIX + targetUserId;

        // SINTER 求两个Set的交集
        Set<String> commonIds = stringRedisTemplate.opsForSet().intersect(key1, key2);
        if (commonIds == null || commonIds.isEmpty()) {
            return Result.ok(Collections.emptyList());
        }
        return Result.ok(commonIds);
    }

    @Override
    public Set<String> follows(Long userId) {
        String key = FOLLOWS_PREFIX + userId;
        return stringRedisTemplate.opsForSet().members(key);
    }

    @Override
    public Set<String> fans(Long userId) {
        String key = FANS_PREFIX + userId;
        return stringRedisTemplate.opsForSet().members(key);
    }
}

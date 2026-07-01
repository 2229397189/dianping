package com.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.Blog;
import com.hmdp.mapper.BlogMapper;
import com.hmdp.service.IBlogService;
import com.hmdp.service.IUserService;
import com.hmdp.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 探店博客服务实现
 *
 * 点赞功能设计（基于Redis SortedSet）：
 * ┌─────────────────────────────────────────────────────┐
 * │ Redis Key: blog:liked:{blogId}                     │
 * │ Value: SortedSet (score=timestamp, member=userId)   │
 * │                                                     │
 * │ 操作:                                                │
 * │ - ZADD: 点赞（score为当前时间戳）                      │
 * │ - ZREM: 取消点赞                                     │
 * │ - ZCARD: 获取总点赞数                                 │
 * │ - ZREVRANGE: Top5点赞用户排行                         │
 * │ - ZSCORE: 判断当前用户是否已点赞                       │
 * └─────────────────────────────────────────────────────┘
 *
 * 一人一赞：同一用户对同一博客只能点赞一次（ZSCORE检查）
 */
@Service
public class BlogServiceImpl extends ServiceImpl<BlogMapper, Blog> implements IBlogService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private IUserService userService;

    private static final String BLOG_LIKED_PREFIX = "blog:liked:";
    private static final String BLOG_FEED_PREFIX = "feed:";

    @Override
    public Result queryHotBlog(Integer current) {
        // 分页查询热门博客（按点赞数排序）
        Page<Blog> page = query()
                .orderByDesc("liked")
                .page(new Page<>(current, System.getProperty("limit", "10")));

        // 查询每篇博客的作者信息和当前用户的点赞状态
        List<Blog> records = page.getRecords();
        records.forEach(blog -> {
            queryBlogUser(blog);
            isBlogLiked(blog);
        });

        return Result.ok(page);
    }

    @Override
    public Result queryBlogById(Long id) {
        // 1. 查询博客
        Blog blog = getById(id);
        if (blog == null) {
            return Result.fail("博客不存在");
        }
        // 2. 查询博主信息
        queryBlogUser(blog);
        // 3. 查询当前用户是否已点赞
        isBlogLiked(blog);
        return Result.ok(blog);
    }

    /**
     * 点赞功能（基于SortedSet，支持Top5排行）
     * 同一用户同一博客只能点赞一次（一人一赞）
     */
    @Override
    public Result likeBlog(Long id) {
        // 1. 获取当前登录用户
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Result.fail("请先登录");
        }

        // 2. 判断是否已经点赞
        String key = BLOG_LIKED_PREFIX + id;
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());

        if (score != null) {
            // 已点赞 → 取消点赞
            stringRedisTemplate.opsForZSet().remove(key, userId.toString());
            // 更新数据库点赞数
            update().setSql("liked = liked - 1").eq("id", id).update();
        } else {
            // 未点赞 → 执行点赞（score为时间戳，用于排序）
            stringRedisTemplate.opsForZSet().add(key, userId.toString(), System.currentTimeMillis());
            // 更新数据库点赞数
            update().setSql("liked = liked + 1").eq("id", id).update();
        }

        return Result.ok();
    }

    /**
     * 查询Top5点赞用户列表（用于展示点赞排行榜）
     */
    @Override
    public Result likes(Long id) {
        String key = BLOG_LIKED_PREFIX + id;

        // ZREVRANGE 查询Top5（按分数降序）
        Set<String> top5Users = stringRedisTemplate.opsForZSet()
                .reverseRange(key, 0, 4);

        if (top5Users == null || top5Users.isEmpty()) {
            return Result.ok(Collections.emptyList());
        }

        // 解析用户ID并查询用户详情
        List<Long> ids = top5Users.stream()
                .map(Long::valueOf)
                .collect(Collectors.toList());

        List<UserDTO> userDTOS = ids.stream()
                .map(userService::queryById)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return Result.ok(userDTOS);
    }

    @Override
    public Result saveBlog(Blog blog) {
        // 设置发布者
        blog.setUserId(UserHolder.getUserId());
        blog.setCreateTime(LocalDateTime.now());
        save(blog);

        // 推送到关注者的收件箱（Feed流 - 推模式）
        // TODO: 实现推流逻辑（查询粉丝列表，将博客ID写入每个粉丝的feed）

        return Result.ok(blog.getId());
    }

    @Override
    public Result queryMyBlog(Integer current) {
        Long userId = UserHolder.getUserId();
        Page<Blog> page = query()
                .eq("user_id", userId)
                .orderByDesc("liked")
                .page(new Page<>(current, 10));
        return Result.ok(page);
    }

    // ==================== 内部辅助方法 ====================

    /**
     * 查询博主信息并设置到博客对象
     */
    private void queryBlogUser(Blog blog) {
        Long userId = blog.getUserId();
        UserDTO userDTO = userService.queryById(userId);
        blog.setIcon(userDTO != null ? userDTO.getIcon() : "");
        blog.setNickName(userDTO != null ? userDTO.getNickName() : "未知用户");
    }

    /**
     * 判断当前用户是否已点赞该博客
     */
    private void isBlogLiked(Blog blog) {
        UserDTO userDTO = UserHolder.getUser();
        if (userDTO == null) return;  // 未登录不查询点赞状态

        String key = BLOG_LIKED_PREFIX + blog.getId();
        Double score = stringRedisTemplate.opsForZSet().score(key, userDTO.getId().toString());
        blog.setIsLiked(score != null);  // true=已点赞, false=未点赞
    }
}

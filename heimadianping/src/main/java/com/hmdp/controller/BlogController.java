package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.entity.Blog;
import com.hmdp.service.IBlogService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 探店博客控制器 - 达人探店模块
 *
 * API列表：
 * GET  /blog/hot          - 热门博客列表（滚动分页）
 * GET  /blog/{id}         - 博客详情（含点赞状态）
 * PUT  /blog/like/{id}    - 点赞/取消点赞（SortedSet）
 * GET  /blog/likes/{id}   - Top5点赞排行榜
 * POST /blog              - 发布探店博客
 * GET  /blog/of/me        - 我的博客列表
 */
@RestController
@RequestMapping("/blog")
public class BlogController {

    @Resource
    private IBlogService blogService;

    /**
     * 热门博客列表（按点赞数降序）
     */
    @GetMapping("/hot")
    public Result queryHotBlog(
            @RequestParam(value = "current", defaultValue = "1") Integer current) {
        return blogService.queryHotBlog(current);
    }

    /**
     * 博客详情（含作者信息和当前用户点赞状态）
     */
    @GetMapping("/{id}")
    public Result queryBlogById(@PathVariable("id") Long id) {
        return blogService.queryBlogById(id);
    }

    /**
     * 点赞功能（SortedSet实现一人一赞 + 排行榜）
     * 同一用户同一博客只能点赞一次
     */
    @PutMapping("/like/{id}")
    public Result likeBlog(@PathVariable("id") Long id) {
        return blogService.likeBlog(id);
    }

    /**
     * Top5点赞用户排行（ZREVRANGE获取前5名）
     */
    @GetMapping("/likes/{id}")
    public Result likes(@PathVariable("id") Long id) {
        return blogService.likes(id);
    }

    /**
     * 发布探店博客
     */
    @PostMapping
    public Result saveBlog(@RequestBody Blog blog) {
        return blogService.saveBlog(blog);
    }

    /**
     * 我的博客列表
     */
    @GetMapping("/of/me")
    public Result myBlog(
            @RequestParam(value = "current", defaultValue = "1") Integer current) {
        return blogService.queryMyBlog(current);
    }
}

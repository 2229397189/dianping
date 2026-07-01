package com.hmdp.service;

import com.hmdp.dto.Result;
import com.hmdp.entity.Blog;

/**
 * 探店博客服务接口 - 达人探店模块
 * 核心功能：
 * 1. 发布探店博客
 * 2. 查看博客详情
 * 3. 点赞（SortedSet实现排行榜）
 * 4. 查询我的点赞（Top5）
 * 5. 热门博客列表（滚动分页）
 */
public interface IBlogService {
    Result queryHotBlog(Integer current);
    Result queryBlogById(Long id);
    Result likeBlog(Long id);
    Result likes(Long id);
    Result saveBlog(Blog blog);
    Result queryMyBlog(Integer current);
}

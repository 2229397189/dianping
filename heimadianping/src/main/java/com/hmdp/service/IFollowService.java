package com.hmdp.service;

import com.hmdp.dto.Result;
import java.util.Set;

/**
 * 关注服务接口 - 好友关注模块
 * 核心功能：
 * 1. 关注/取消关注（Redis Set）
 * 2. 共同关注（Set交集）
 * 3. 关注列表 / 粉丝列表
 * 4. Feed流推送（Scroll滚动分页）
 */
public interface IFollowService {
    /** 关注 */
    Result follow(Long followUserId, Boolean isFollow);
    /** 取消关注 */
    Result unfollow(Long followUserId);
    /** 是否关注 */
    Boolean isFollow(Long followUserId);
    /** 共同关注（两个用户的关注列表取交集） */
    Result commonFollows(Long id);
    /** 我的关注列表 */
    Set<String> follows(Long userId);
    /** 我的粉丝列表 */
    Set<String> fans(Long userId);
}

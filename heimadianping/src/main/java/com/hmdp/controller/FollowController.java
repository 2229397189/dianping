package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.service.IFollowService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Set;

/**
 * 关注控制器 - 好友关注模块
 *
 * API列表：
 * PUT  /follow/{id}/{isFollow}  - 关注/取消关注
 * GET  /follow/or/common/{id}   - 共同关注（SINTER交集）
 * GET  /follows/{userId}        - 关注列表
 * GET  /fans/{userId}           - 粉丝列表
 */
@RestController
@RequestMapping("/follow")
public class FollowController {

    @Resource
    private IFollowService followService;

    /**
     * 关注/取消关注（Redis Set操作）
     */
    @PutMapping("/{id}/{isFollow}")
    public Result follow(@PathVariable("id") Long followUserId,
                         @PathVariable("isFollow") Boolean isFollow) {
        return followService.follow(followUserId, isFollow);
    }

    /**
     * 共同关注（SINTER求两个Set的交集）
     * 场景："我和TA都关注了谁"
     */
    @GetMapping("/or/common/{id}")
    public Result commonFollows(@PathVariable("id") Long targetUserId) {
        return followService.commonFollows(targetUserId);
    }

    /**
     * 查询某用户的关注列表
     */
    @GetMapping("/list/{userId}")
    public Set<String> follows(@PathVariable("userId") Long userId) {
        return followService.follows(userId);
    }

    /**
     * 查询某用户的粉丝列表
     */
    @GetMapping("/fans/{userId}")
    public Set<String> fans(@PathVariable("userId") Long userId) {
        return followService.fans(userId);
    }
}

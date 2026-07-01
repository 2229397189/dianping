package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户关注关系
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tb_follow")
public class Follow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;       // 关注者ID
    private Long followUserId; // 被关注者ID
    private LocalDateTime createTime;
}

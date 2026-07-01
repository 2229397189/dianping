package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 探店博客/点评
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tb_blog")
public class Blog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long shopId;
    private Long userId;
    private Boolean isLiked;
    private Integer liked;
    private String title;
    private String images;
    private String content;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

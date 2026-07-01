package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 商户/店铺实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tb_shop")
public class Shop {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long typeId;
    private String name;
    private String images;
    private String address;
    private Double x;  // 经度
    private Double y;  // 纬度
    private Long avgPrice;
    private Integer sales;
    private Integer comments;
    private Integer score;
    private String openHours;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

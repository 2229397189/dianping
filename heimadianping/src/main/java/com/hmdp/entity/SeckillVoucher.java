package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 秒杀优惠券
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tb_seckill_voucher")
public class SeckillVoucher {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long voucherId;
    private Integer stock;       // 库存
    private LocalDateTime beginTime; // 开始时间
    private LocalDateTime endTime;   // 结束时间
    private LocalDateTime updateTime;
    private LocalDateTime createTime;
}

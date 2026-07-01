package com.hmdp.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户信息传输对象（脱敏）
 */
@Data
public class UserDTO implements Serializable {
    private Long id;
    private String nickName;
    private String icon;
}

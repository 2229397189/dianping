package com.hmdp.utils;

import com.hmdp.dto.UserDTO;

/**
 * 用户上下文持有器（基于ThreadLocal实现用户信息传递）
 * 在拦截器中存入，在Service/Controller中取出，最后在拦截器afterCompletion中清除
 */
public final class UserHolder {

    private static final ThreadLocal<UserDTO> tl = new ThreadLocal<>();

    public static void saveUser(UserDTO user) {
        tl.set(user);
    }

    public static UserDTO getUser() {
        return tl.get();
    }

    public static Long getUserId() {
        return tl.get().getId();
    }

    public static void removeUser() {
        tl.remove();
    }
}

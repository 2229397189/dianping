package com.hmdp.interceptor;

import com.hmdp.dto.UserDTO;
import com.hmdp.utils.UserHolder;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 登录校验拦截器
 * 用于判断是否已登录（ThreadLocal中是否有用户信息）
 */
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 判断ThreadLocal中是否有用户
        if (UserHolder.getUser() == null) {
            // 未登录，返回401状态码
            response.setStatus(401);
            response.setContentType("application/json;charset=utf-8");
            response.getWriter().write("{\"success\":false,\"errorMsg\":\"未登录\"}");
            return false;
        }
        // 已登录，放行
        return true;
    }
}

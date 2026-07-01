package com.hmdp.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.IUserService;
import com.hmdp.utils.RegexUtils;
import com.hmdp.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现 - 短信登录（Redis共享Session方案）
 *
 * 核心设计：
 * 1. 验证码存入Redis，设置5分钟过期
 * 2. 登录成功后，用随机UUID作为Token，用户信息以Hash结构存入Redis
 * 3. Token返回给客户端，后续请求通过Header携带Token
 * 4. RefreshTokenInterceptor拦截所有请求，从Redis恢复用户到ThreadLocal
 * 5. LoginInterceptor校验ThreadLocal中是否有用户信息
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result sendCode(String phone) {
        // 1. 校验手机号格式
        if (RegexUtils.isPhoneInvalid(phone)) {
            return Result.fail("手机号格式错误");
        }

        // 2. 生成6位随机验证码
        String code = RandomUtil.randomNumbers(6);

        // 3. 存入Redis，5分钟有效期
        String key = "login:code:" + phone;
        stringRedisTemplate.opsForValue().set(key, code, 5, TimeUnit.MINUTES);

        // 4. 模拟发送短信（实际项目中调用阿里云/腾讯云短信API）
        log.info("【模拟短信发送】手机号：{}，验证码：{}", phone, code);

        return Result.ok("验证码发送成功");
    }

    @Override
    public Result login(LoginFormDTO loginForm) {
        String phone = loginForm.getPhone();
        String code = loginForm.getCode();

        // 1. 校验手机号
        if (RegexUtils.isPhoneInvalid(phone)) {
            return Result.fail("手机号格式错误");
        }

        // 2. 从Redis获取验证码并比对
        String redisCode = stringRedisTemplate.opsForValue().get("login:code:" + phone);
        if (redisCode == null || !redisCode.equals(code)) {
            return Result.fail("验证码错误或已过期");
        }

        // 3. 验证码使用后立即删除（防重复使用）
        stringRedisTemplate.delete("login:code:" + phone);

        // 4. 查询或创建用户
        User user = query().eq("phone", phone).one();
        if (user == null) {
            user = createUserWithPhone(phone);
        }

        // 5. 生成Token并存入Redis（Hash结构存储用户信息）
        String token = UUID.randomUUID().toString(true);
        String tokenKey = "login:token:" + token;
        stringRedisTemplate.opsForHash().put(tokenKey, "id", user.getId().toString());
        stringRedisTemplate.opsForHash().put(tokenKey, "nickName", user.getNickName());
        stringRedisTemplate.opsForHash().put(tokenKey, "icon", user.getIcon() == null ? "" : user.getIcon());

        // Token有效期30分钟（RefreshTokenInterceptor会自动续期）
        stringRedisTemplate.expire(tokenKey, 30, TimeUnit.MINUTES);

        // 6. 返回Token给客户端
        return Result.ok(token);
    }

    @Override
    public Result me() {
        UserDTO userDTO = UserHolder.getUser();
        return Result.ok(userDTO);
    }

    @Override
    public UserDTO queryById(Long userId) {
        User user = getById(userId);
        if (user == null) return null;
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setNickName(user.getNickName());
        dto.setIcon(user.getIcon());
        return dto;
    }

    /**
     * 创建新用户（手机号注册）
     */
    private User createUserWithPhone(String phone) {
        User user = new User();
        user.setPhone(phone);
        user.setNickName("user_" + RandomUtil.randomString(8));
        user.setPassword("");
        save(user);
        return user;
    }
}

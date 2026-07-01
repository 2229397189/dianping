package com.hmdp.utils;

import java.util.regex.Pattern;

/**
 * 正则工具类
 */
public class RegexUtils {
    /**
     * 手机号正则
     */
    public static boolean isPhoneInvalid(String phone) {
        return mismatch(phone, RegexPatterns.PHONE_REGEX);
    }

    /**
     * 验证码正则（6位数字）
     */
    public static boolean isCodeInvalid(String code) {
        return mismatch(code, RegexPatterns.CODE_REGEX);
    }

    /**
     * 校验是否不符合正则格式
     */
    private static boolean mismatch(String str, String regex) {
        if (str == null || str.length() == 0) {
            return true;
        }
        return !Pattern.matches(regex, str);
    }

    /**
     * 正则表达式常量
     */
    public class RegexPatterns {
        /**
         * 手机号正则
         */
        public static final String PHONE_REGEX = "^1([38][0-9]|4[579]|5[0-35-9]|6[6]|7[0135678]|9[89])\\d{8}$";
        /**
         * 验证码正则（6位数字）
         */
        public static final String CODE_REGEX = "^\\d{6}$";
        /**
         * 密码正则（8-20位字母数字组合）
         */
        public static final String PASSWORD_REGEX = "^[a-zA-Z0-9_]{8,20}$";
    }
}

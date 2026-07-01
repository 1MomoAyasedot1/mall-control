package com.macro.mall;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class user {
    public static void main(String[] args) {
        // 你要设置的密码
        String rawPassword = "123456";

        // 使用 BCrypt 加密
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encodedPassword = encoder.encode(rawPassword);

        System.out.println("明文密码: " + rawPassword);
        System.out.println("加密后密码: " + encodedPassword);
    }
}
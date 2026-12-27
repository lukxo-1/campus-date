package com.lukxo.campusdate.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** 提供密码哈希与匹配组件，不启用 Spring Security Web 过滤链。 */
@Configuration(proxyBeanMethods = false)
public class PasswordConfiguration {

    /** BCrypt 工作因子；影响计算成本，不由用户密码内容决定。 */
    private static final int BCRYPT_STRENGTH = 10;

    /** 注册调用 encode，登录调用 matches；不自行实现哈希或密码解密。 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_STRENGTH);
    }
}

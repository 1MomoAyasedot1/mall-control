package com.macro.mall.security.config;

import com.macro.mall.security.component.DynamicAuthorizationManager;
import com.macro.mall.security.component.JwtAuthenticationTokenFilter;
import com.macro.mall.security.component.RestAuthenticationEntryPoint;
import com.macro.mall.security.component.RestfulAccessDeniedHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthenticatedAuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


/**
 * SpringSecurity相关配置，仅用于配置SecurityFilterChain
 * Created by macro on 2019/11/5.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private IgnoreUrlsConfig ignoreUrlsConfig;
    @Autowired
    private RestfulAccessDeniedHandler restfulAccessDeniedHandler;
    @Autowired
    private RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    @Autowired
    private JwtAuthenticationTokenFilter jwtAuthenticationTokenFilter;
    @Autowired(required = false)
    private DynamicAuthorizationManager dynamicAuthorizationManager;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception {
        httpSecurity.authorizeHttpRequests(registry -> {
                    // 不需要保护的资源路径允许访问
                    for (String url : ignoreUrlsConfig.getUrls()) {
                        registry.requestMatchers(url).permitAll();
                    }
                    // 登录接口放行
                    registry.requestMatchers("/admin/login").permitAll();
                    registry.requestMatchers("/admin/register").permitAll();

                    // ===== 👇 新增：放行商城接口（所有用户可访问） =====
                    // 商品相关
                    registry.requestMatchers("/product/**").permitAll();
                    // 订单相关（商城用户下单、付款、确认收货）
                    registry.requestMatchers("/order/create").permitAll();
                    registry.requestMatchers("/order/pay/**").permitAll();
                    registry.requestMatchers("/order/confirm/**").permitAll();
                    // 订单查询（用户查看自己的订单）
                    registry.requestMatchers("/order/list").permitAll();

                    // 营销相关（展示用）
                    registry.requestMatchers("/coupon/**").permitAll();
                    registry.requestMatchers("/flash/**").permitAll();
                    registry.requestMatchers("/home/**").permitAll();

                    // 允许跨域请求的OPTIONS请求
                    registry.requestMatchers(HttpMethod.OPTIONS).permitAll();
                })
                // 其他请求需要身份认证
                .authorizeHttpRequests(registry -> registry.anyRequest()
                        .access(dynamicAuthorizationManager == null ? AuthenticatedAuthorizationManager.authenticated() : dynamicAuthorizationManager)
                )
                // 关闭跨站请求防护
                .csrf(AbstractHttpConfigurer::disable)
                // 关闭跨域限制
                .cors(AbstractHttpConfigurer::disable)
                // 修改Session生成策略为无状态会话
                .sessionManagement(configurer -> configurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 自定义权限拒绝处理类
                .exceptionHandling(configurer -> configurer.accessDeniedHandler(restfulAccessDeniedHandler).authenticationEntryPoint(restAuthenticationEntryPoint))
                // 自定义权限拦截器JWT过滤器
                .addFilterBefore(jwtAuthenticationTokenFilter, UsernamePasswordAuthenticationFilter.class);
        return httpSecurity.build();
    }

}
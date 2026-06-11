package com.example.attendance.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // 开启方法级别的权限控制 (支持 @PreAuthorize)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 核心组件：用于在代码中手动触发登录校验
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // 关闭 CSRF，支持前后端分离的 POST 请求
                .headers(headers -> headers
                        .frameOptions(frameOptions -> frameOptions.deny()) // 禁止 iframe 嵌入，防止点击劫持
                )
                .authorizeHttpRequests(auth -> auth
                        // 1. 放行登录和注册接口，谁都能访问
                        .requestMatchers("/api/user/login", "/api/user/register",
                                "/register", "/login", "/doRegister",
                                "/doWebLogin","/error", "/setup",
                                "/api/user/setAdmin",
                                "/webjars/**", "/css/**", "/js/**", "/images/**",
                                "/checkin/scan/**").permitAll()

                        // 2. 管理员专属：学生管理（CRUD）和数据迁移
                        .requestMatchers("/students", "/student/add", "/student/save",
                                "/student/edit/**", "/student/delete/**",
                                "/admin/migrate", "/student/migrate").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // 3. 教师和管理员：考勤导入 + 学生批量导入
                        .requestMatchers("/attendance/upload", "/attendance/import",
                                "/student/import").hasAnyRole("TEACHER", "ADMIN")

                        // 3.5 导出功能：所有登录用户均可使用（STUDENT 仅导出自己的记录）
                        .requestMatchers("/attendance/export").authenticated()

                        // 4. 教师和管理员：随机点名功能
                        .requestMatchers("/rollcall", "/rollcall/history", "/rollcall/api/**").hasAnyRole("TEACHER", "ADMIN")

                        // 5. 其他所有接口都需要登录才能访问
                        .anyRequest().authenticated()
                );

        // 注意：我们删掉了之前的 .formLogin() 和 .httpBasic()
        // 因为我们要自己写 JSON 接口来实现登录啦！

        // 配置退出登录（允许 GET 请求退出）
        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login")
                .invalidateHttpSession(true)
                .permitAll()
        );

        return http.build();
    }
}
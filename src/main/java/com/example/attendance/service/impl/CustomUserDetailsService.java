package com.example.attendance.service.impl;

import com.example.attendance.dao.UserRepository;
// ⚠️ 极其重要的避坑点：这里导入的是你自己的实体类 User
import com.example.attendance.entity.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1. 从数据库查询用户
        // (注意：这需要你在 UserRepository 接口中定义好 User findByUsername(String username); 方法)
        User user = userRepository.findByUsername(username);

        if (user == null) {
            throw new UsernameNotFoundException("该用户名不存在！");
        }

        // 2. 构建并返回 Spring Security 专属的 UserDetails 对象
        // ⚠️ 极其重要的避坑点：这里的 User 是 Spring Security 自带的类，不是你的实体类！
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword()) // 这里传入的必须是数据库里查出来的 BCrypt 密文
                .roles(user.getRole())        // 假设你的 User 实体有 getRole() 方法
                .build();
    }
}
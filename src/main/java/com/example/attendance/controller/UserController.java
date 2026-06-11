package com.example.attendance.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import com.example.attendance.common.Result;
import com.example.attendance.dao.UserDao;
import com.example.attendance.dao.UserRepository;
import com.example.attendance.entity.User;
import com.example.attendance.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

//统一接口前缀： /api/user
@RestController
@RequestMapping("/api/user")
public class UserController {

    // ================= 1. 依赖注入区 =================
    @Autowired
    private UserDao userDao;

    @Autowired
    private UserService userService;

    // Spring Security 相关的新依赖
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    // 保留这唯一的全参构造函数，Spring 会自动帮我们注入这三个 final 变量
    public UserController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    // ================= 2. 内部类定义区 =================
    /**
     * 接收登录参数的内部类
     */
    public static class LoginRequest {
        private String username;
        private String password;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }


    // ================= 3. 业务接口区 =================

    // 1. 新增用户
    @PostMapping("/add")
    public String addUser(@RequestBody User user) {
        userDao.insert(user);
        return "添加成功";
    }

    // 2. 根据ID删除用户
    @DeleteMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id) {
        userDao.deleteById(id);
        return "删除成功";
    }

    // 3. 修改用户信息
    @PutMapping("/update")
    public String updateUser(@RequestBody User user) {
        userDao.update(user);
        return "修改成功";
    }

    // 4. 获取所有用户列表
    @GetMapping("/list")
    public List<User> getAllUsers() {
        return userDao.findAll();
    }

    // 5. 根据ID获取单个用户
    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        return userDao.findById(id);
    }

    // 6. 获取所有老师
    @GetMapping("/teachers")
    public List<User> getTeachers() {
        return userDao.findAllTeachers();
    }

    /**
     * 7. 注册接口 (整合 Spring Security 加密)
     */
    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        // 1. 检查用户名是否存在
        if (userRepository.findByUsername(user.getUsername()) != null) {
            return Result.fail("该用户名已被注册！"); // 完美适配了你的 Result.fail
        }

        // 2. 密码加密存储
        String rawPassword = user.getPassword();
        user.setPassword(passwordEncoder.encode(rawPassword));

        // 3. 赋予默认角色
        if (user.getRole() == null) {
            user.setRole("STUDENT");
        }

        // 4. 保存用户信息
        userRepository.save(user);

        return Result.success("注册成功！");
    }

    /**
     * 8. 登录接口 (完全由 Spring Security 的 AuthenticationManager 接管)
     */
    /**
     * 8. 登录接口 (修复 Spring Boot 3.x Session 丢失问题)
     */
    @PostMapping("/login")
    // 注意：这里的参数增加了 request 和 response
    public Result login(@RequestBody LoginRequest loginReq,
                        HttpServletRequest request,
                        HttpServletResponse response) {
        try {
            // 1. 验证用户名和密码
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginReq.getUsername(), loginReq.getPassword())
            );

            // 2. 生成认证信息，存入当前安全上下文
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // 3. 【超级关键！】Spring Boot 3.x 必须手动将上下文保存进 Session
            SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
            contextRepository.saveContext(SecurityContextHolder.getContext(), request, response);

            return Result.success("登录成功！");

        } catch (Exception e) {
            return Result.fail("用户名或密码错误！");
        }
    }

    /**
     * 9. 将指定用户提升为管理员（用于初始化，生产环境应删除）
     */
    @PostMapping("/setAdmin")
    public Result setAdmin(@RequestParam String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return Result.fail("用户 " + username + " 不存在");
        }
        user.setRole("ADMIN");
        userRepository.save(user);
        return Result.success("已将 " + username + " 提升为管理员");
    }
}
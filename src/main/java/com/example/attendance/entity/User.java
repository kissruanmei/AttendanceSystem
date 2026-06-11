package com.example.attendance.entity;

import jakarta.persistence.*; // 注意：Spring Boot 3.x 使用 jakarta 命名空间
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data                // 自动生成 Getter, Setter, toString, hashCode, equals
@NoArgsConstructor   // 自动生成无参构造
@AllArgsConstructor  // 自动生成全参构造
@Entity              // 声明这是一个 JPA 实体类
@Table(name = "[user]") // 关键：SQL Server 中 user 是关键字，必须用方括号包裹
public class User {

    @Id // 声明为主键
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 设置主键自增（符合 SQL Server 的 Identity）
    private Long id;

    // unique=true 保证用户名不重复
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    // 映射数据库中的 real_name 字段，避免 JDBC 时期的手动映射麻烦
    @Column(name = "real_name")
    private String realname;

    private String role;
    // 联系电话
    private String phone;

    // 电子邮箱
    private String email;

    // 用户状态 (我们在 Java 代码层面直接赋予默认值 "ACTIVE"，双重保险)
    private String status = "ACTIVE";
}
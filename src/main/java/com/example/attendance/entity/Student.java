package com.example.attendance.entity;

import jakarta.persistence.*; // Spring Boot 3.x 必须使用 jakarta 命名空间
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data                // 自动生成 Getter, Setter, toString 等
@NoArgsConstructor   // 必须有无参构造（JPA 强制要求）
@AllArgsConstructor  // 全参构造
@Entity              // 声明这是一个 JPA 实体类
@Table(name = "student") // 对应数据库中的表名
public class Student {

    @Id // 声明为主键
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 主键自增
    private Long id; // 建议增加一个长整型的自增 ID 作为数据库主键，这更符合开发规范

    @Column(name = "student_id", unique = true, nullable = false)
    private String studentId; // 学号

    @Column(nullable = false)
    private String name; // 名字

    @Column(name = "class_name")
    private String className; // 班级

    private Integer age; // 年龄

    @Column(length = 10)
    private String gender; // 性别

    @Column(length = 100)
    private String college; // 学院

    @Column(length = 20)
    private String grade; // 年级

    @Column(length = 100)
    private String major; // 专业
}
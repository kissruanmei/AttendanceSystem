package com.example.attendance.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

/**
 * 点名记录实体类
 * 记录每次随机点名的结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "roll_call")
public class RollCall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 被点名的学生
     */
    @ManyToOne
    @JoinColumn(name = "student_id")
    private Student student;

    /**
     * 班级名称
     */
    @Column(name = "class_name", length = 50)
    private String className;

    /**
     * 点名教师姓名
     */
    @Column(name = "teacher_name", length = 50)
    private String teacherName;

    /**
     * 点名时间
     */
    @Column(name = "call_time")
    private LocalDateTime callTime;

    /**
     * 记录创建时间
     */
    @Column(name = "create_time")
    private LocalDateTime createTime;

    /**
     * 自动填充创建时间和点名时间
     */
    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
        if (this.callTime == null) {
            this.callTime = LocalDateTime.now();
        }
    }
}

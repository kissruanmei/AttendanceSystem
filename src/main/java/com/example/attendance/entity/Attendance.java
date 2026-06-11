package com.example.attendance.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "attendance")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 保持你原本优秀的多对一关联设计！
    @ManyToOne
    @JoinColumn(name = "student_id") // 数据库中的外键列名
    private Student student;

    @Column(name = "course_name")
    private String courseName; // 保持你的课程名设计

    @Column(name = "attendance_time")
    private LocalDateTime attendanceTime; // 签到时间 (对应课件的 check_in_time)

    @Column(length = 20)
    private String status; // 状态：正常、迟到、早退、缺勤

    // ================= 👇 下面是我们根据本周课件，需要追加的字段 =================

    @Column(name = "seat_row")
    private Byte seatRow; // 座位：排

    @Column(name = "seat_col")
    private Byte seatCol; // 座位：列

    @Column(length = 15)
    private String ip; // 打卡时的网络 IP 地址

    @Column(name = "create_time")
    private LocalDateTime createTime; // 记录创建时间

    /**
     * 学姐赠送的隐藏魔法：@PrePersist
     * 作用：在保存到数据库的前一瞬间，自动执行这个方法。
     * 这样你就不需要在写业务逻辑时手动去 set 时间啦！
     */
    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now(); // 自动生成记录创建时间
        if (this.attendanceTime == null) {
            this.attendanceTime = LocalDateTime.now(); // 如果前端没传打卡时间，默认设为当前时间
        }
    }
}
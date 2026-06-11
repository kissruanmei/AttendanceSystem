package com.example.attendance.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 签到会话实体 — 教师/管理员发起签到，生成二维码供学生扫码签到
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "checkin_session")
public class CheckInSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 课程名称 */
    @Column(name = "course_name", nullable = false)
    private String courseName;

    /** 发起签到的教师/管理员用户名 */
    @Column(name = "creator_username", nullable = false)
    private String creatorUsername;

    /** 二维码唯一令牌（UUID） */
    @Column(name = "qr_token", unique = true, nullable = false, length = 64)
    private String qrToken;

    /** 会话创建时间 */
    @Column(name = "create_time")
    private LocalDateTime createTime;

    /** 会话过期时间（默认创建后30分钟有效） */
    @Column(name = "expire_time")
    private LocalDateTime expireTime;

    /** 会话状态：ACTIVE（有效） / EXPIRED（已过期） / CLOSED（手动关闭） */
    @Column(length = 20)
    private String status;

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
        if (this.qrToken == null || this.qrToken.isEmpty()) {
            this.qrToken = UUID.randomUUID().toString().replace("-", "");
        }
        if (this.expireTime == null) {
            this.expireTime = this.createTime.plusMinutes(30); // 默认30分钟有效
        }
        if (this.status == null) {
            this.status = "ACTIVE";
        }
    }
}

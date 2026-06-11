package com.example.attendance.dao;

import com.example.attendance.entity.CheckInSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CheckInSessionRepository extends JpaRepository<CheckInSession, Long> {

    /** 根据二维码令牌查找签到会话 */
    Optional<CheckInSession> findByQrToken(String qrToken);

    /** 根据令牌和状态查找（只查有效的会话） */
    Optional<CheckInSession> findByQrTokenAndStatus(String qrToken, String status);
}

package com.example.attendance.dao;

import com.example.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long>, JpaSpecificationExecutor<Attendance> {
    // 关联查询：根据学生的主键 ID 查询其所有考勤记录
    List<Attendance> findByStudentId(Long studentId);

    // 扩展查询：查询某门课程的所有考勤
    List<Attendance> findByCourseName(String courseName);

    // ===== JPA 方法名衍生查询 =====

    // 统计某学生在指定日期范围内的总考勤次数
    long countByStudentIdAndAttendanceTimeBetween(Long studentId, LocalDateTime startTime, LocalDateTime endTime);

    // 统计某学生在指定日期范围内、指定状态的考勤次数
    long countByStudentIdAndAttendanceTimeBetweenAndStatus(Long studentId, LocalDateTime startTime, LocalDateTime endTime, String status);

    // ===== @Query 注解 (JPQL) =====

    // 统计某学生在指定日期范围内的总考勤次数（JPQL写法）
    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student.id = :studentId AND a.attendanceTime BETWEEN :startTime AND :endTime")
    long countByStudentIdAndDateRange(@Param("studentId") Long studentId,
                                      @Param("startTime") LocalDateTime startTime,
                                      @Param("endTime") LocalDateTime endTime);

    // 统计某学生在指定日期范围内、指定状态的考勤次数（JPQL写法）
    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student.id = :studentId AND a.attendanceTime BETWEEN :startTime AND :endTime AND a.status = :status")
    long countByStudentIdAndDateRangeAndStatus(@Param("studentId") Long studentId,
                                               @Param("startTime") LocalDateTime startTime,
                                               @Param("endTime") LocalDateTime endTime,
                                               @Param("status") String status);
}

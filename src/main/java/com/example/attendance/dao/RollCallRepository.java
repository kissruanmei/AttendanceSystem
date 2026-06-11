package com.example.attendance.dao;

import com.example.attendance.entity.RollCall;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 点名记录数据访问层
 */
@Repository
public interface RollCallRepository extends JpaRepository<RollCall, Long> {

    /**
     * 按班级查询点名记录（分页）
     */
    Page<RollCall> findByClassNameOrderByCallTimeDesc(String className, Pageable pageable);

    /**
     * 按教师姓名查询点名记录（分页）
     */
    Page<RollCall> findByTeacherNameOrderByCallTimeDesc(String teacherName, Pageable pageable);

    /**
     * 按班级和教师查询点名记录（分页）
     */
    Page<RollCall> findByClassNameAndTeacherNameOrderByCallTimeDesc(String className, String teacherName, Pageable pageable);

    /**
     * 查询指定时间范围内的点名记录
     */
    List<RollCall> findByCallTimeBetween(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 统计某学生被点名的次数
     */
    long countByStudentId(Long studentId);

    /**
     * 统计某班级的点名次数
     */
    long countByClassName(String className);

    /**
     * 查询最近的点名记录（限制条数）
     */
    @Query("SELECT rc FROM RollCall rc ORDER BY rc.callTime DESC")
    List<RollCall> findRecentCalls(Pageable pageable);

    /**
     * 按班级查询最近的点名记录
     */
    @Query("SELECT rc FROM RollCall rc WHERE rc.className = :className ORDER BY rc.callTime DESC")
    List<RollCall> findRecentCallsByClass(@Param("className") String className, Pageable pageable);
}

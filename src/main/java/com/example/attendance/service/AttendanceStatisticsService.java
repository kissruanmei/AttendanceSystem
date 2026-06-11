package com.example.attendance.service;

import com.example.attendance.dao.AttendanceRepository;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dto.StatisticsDTO;
import com.example.attendance.entity.Student;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 考勤统计服务
 * 提供按学生、日期范围的考勤统计功能
 */
@Service
public class AttendanceStatisticsService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private StudentRepository studentRepository;

    /**
     * 获取某学生在指定日期范围内的考勤统计
     *
     * @param studentId 学生主键ID
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return StatisticsDTO 统计结果
     */
    public StatisticsDTO getStatistics(Long studentId, LocalDate startDate, LocalDate endDate) {
        // 将日期转换为 LocalDateTime（开始时间取当天00:00，结束时间取当天23:59:59）
        LocalDateTime startTime = startDate.atStartOfDay();
        LocalDateTime endTime = endDate.atTime(23, 59, 59);

        // 查询学生信息
        Student student = studentRepository.findById(studentId).orElse(null);

        // 使用 @Query JPQL 方式查询统计数据
        long totalCount = attendanceRepository.countByStudentIdAndDateRange(studentId, startTime, endTime);
        long normalCount = attendanceRepository.countByStudentIdAndDateRangeAndStatus(studentId, startTime, endTime, "NORMAL");
        long lateCount = attendanceRepository.countByStudentIdAndDateRangeAndStatus(studentId, startTime, endTime, "LATE");
        long absentCount = attendanceRepository.countByStudentIdAndDateRangeAndStatus(studentId, startTime, endTime, "ABSENT");

        // 构建统计结果
        StatisticsDTO dto = new StatisticsDTO();
        dto.setStudentId(studentId);
        dto.setStudentName(student != null ? student.getName() : "未知");
        dto.setStudentNo(student != null ? student.getStudentId() : "未知");
        dto.setTotalCount(totalCount);
        dto.setNormalCount(normalCount);
        dto.setLateCount(lateCount);
        dto.setAbsentCount(absentCount);

        // 计算出勤率（自动处理除零情况）
        dto.calculateAttendanceRate();

        return dto;
    }
}

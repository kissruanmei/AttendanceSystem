package com.example.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 考勤统计结果 DTO
 * 包含指定时间段内的考勤统计数据
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsDTO {
    private Long studentId;       // 学生ID
    private String studentName;   // 学生姓名
    private String studentNo;     // 学号
    private long totalCount;      // 总打卡次数
    private long normalCount;     // 正常次数
    private long lateCount;       // 迟到次数
    private long absentCount;     // 缺勤次数
    private double attendanceRate; // 出勤率（百分比）

    /**
     * 计算出勤率（正常次数 / 总次数 * 100）
     * 总次数为0时返回0，防止除以零崩溃
     */
    public void calculateAttendanceRate() {
        if (totalCount == 0) {
            this.attendanceRate = 0.0;
        } else {
            this.attendanceRate = (double) normalCount / totalCount * 100;
            // 保留两位小数
            this.attendanceRate = Math.round(this.attendanceRate * 100.0) / 100.0;
        }
    }
}

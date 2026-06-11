package com.example.attendance.service;

import com.example.attendance.dto.ImportResult;
import com.example.attendance.entity.Attendance;
import org.springframework.data.domain.Page;

import java.time.LocalDate;

public interface AttendanceService {
    /**
     * 高级分页查询考勤记录
     */
    Page<Attendance> getAttendancesAdvanced(int page, int size, String sortBy, String sortDir,
                                            String studentNumber, LocalDate startDate, LocalDate endDate, String status);

    /**
     * 从 Excel 文件导入考勤记录
     * @param filePath Excel 文件的完整路径
     * @return 导入结果（成功/失败条数）
     */
    ImportResult importFromExcel(String filePath);
}

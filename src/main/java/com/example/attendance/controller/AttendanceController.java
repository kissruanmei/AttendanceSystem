package com.example.attendance.controller;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dao.UserRepository;
import com.example.attendance.dto.ImportResult;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.example.attendance.common.Result;
import com.example.attendance.entity.Attendance;
import com.example.attendance.service.AttendanceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.PrintWriter;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.data.jpa.domain.Specification;
import com.example.attendance.dao.AttendanceRepository;
@RestController
@RequestMapping("/attendance")

public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }
    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    // 从配置文件读取上传路径
    @Value("${file.upload-dir}")
    private String uploadDir;

    /**
     * 高级多条件分页查询接口 — 仅教师和管理员
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @GetMapping("/search")
    public Result searchAttendances(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "attendanceTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) String studentNumber,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        Page<Attendance> pageResult = attendanceService.getAttendancesAdvanced(
                page, size, sortBy, sortDir, studentNumber, startDate, endDate, status
        );
        return Result.success(pageResult);
    }

    // ================= 👇 2. 新增的权限测试接口 =================

    /**
     * 只有角色为 TEACHER 的用户才能访问此接口
     */
    @PreAuthorize("hasRole('TEACHER')")
    @GetMapping("/teacher-only")
    public String teacherOnly() {
        return "老师好！您已成功访问教师专属接口。";
    }
    /**
     * 按筛选条件导出考勤数据为 CSV — 所有登录用户均可使用
     * STUDENT 角色只能导出自己的记录，TEACHER/ADMIN 可导出全部
     */
    @GetMapping("/export")
    public void exportData(
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String timeRange,
            HttpServletResponse response
    ) throws Exception {
        // === 快捷时间筛选逻辑（与列表页保持一致）===
        LocalDate today = LocalDate.now();
        if (timeRange != null && !timeRange.isEmpty()) {
            if ("today".equals(timeRange)) {
                startDate = today.toString();
                endDate = today.toString();
            } else if ("week".equals(timeRange)) {
                startDate = today.with(java.time.DayOfWeek.MONDAY).toString();
                endDate = today.with(java.time.DayOfWeek.SUNDAY).toString();
            } else if ("month".equals(timeRange)) {
                startDate = today.withDayOfMonth(1).toString();
                endDate = today.withDayOfMonth(today.lengthOfMonth()).toString();
            }
        }

        // 用 final 变量接值，供 lambda 捕获
        final String finalStartDate = startDate;
        final String finalEndDate = endDate;
        final String finalCourseName = courseName;
        final String finalStatus = status;

        // 构建动态查询条件
        Specification<Attendance> spec = (root, query, cb) -> cb.conjunction();

        if (finalCourseName != null && !finalCourseName.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("courseName"), finalCourseName));
        }
        if (finalStartDate != null && !finalStartDate.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("attendanceTime"), LocalDate.parse(finalStartDate).atStartOfDay()));
        }
        if (finalEndDate != null && !finalEndDate.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("attendanceTime"), LocalDate.parse(finalEndDate).atTime(23, 59, 59)));
        }
        if (finalStatus != null && !finalStatus.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), finalStatus));
        }

        // 【权限控制】STUDENT 角色只能导出自己的考勤记录
        Student currentStudent = getCurrentStudent();
        if (currentStudent != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("student"), currentStudent));
        }

        // 1. 设置浏览器响应格式为附件下载
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=attendance_records.csv");

        // 2. 按条件查询并写入 CSV（统一用 getWriter，不能和 getOutputStream 混用）
        PrintWriter writer = response.getWriter();
        writer.write("﻿"); // UTF-8 BOM，防止 Excel 打开中文乱码
        writer.println("记录ID,课程名称,打卡时间,状态,座位");

        List<Attendance> list = attendanceRepository.findAll(spec);
        for (Attendance a : list) {
            String timeStr = a.getAttendanceTime() != null ? a.getAttendanceTime().toString() : "";
            writer.println(a.getId() + "," + a.getCourseName() + "," + timeStr + "," + a.getStatus() + "," + a.getSeatRow() + "排" + a.getSeatCol() + "列");
        }

        writer.flush();
        writer.close();
    }

    /**
     * 文件上传接口 - 导入 Excel 考勤数据 — 仅教师和管理员
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @PostMapping("/import")
    public Result importAttendance(@RequestPart("file") MultipartFile file) {
        // 1. 校验文件是否为空
        if (file == null || file.isEmpty()) {
            return Result.fail(400, "请选择要上传的文件");
        }

        // 2. 校验文件类型（只允许 .xls 和 .xlsx）
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !(originalFilename.endsWith(".xls") || originalFilename.endsWith(".xlsx"))) {
            return Result.fail(400, "仅支持 .xls 或 .xlsx 格式的 Excel 文件");
        }

        try {
            // 3. 确保上传目录存在
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 4. 生成唯一文件名，避免重名覆盖
            String savedName = UUID.randomUUID() + "_" + originalFilename;
            File savedFile = new File(dir, savedName);
            file.transferTo(savedFile);

            // 5. 调用 Service 解析 Excel 并导入数据库
            ImportResult importResult = attendanceService.importFromExcel(savedFile.getAbsolutePath());

            String msg = "导入完成：成功" + importResult.getSuccessCount() + "条，失败" + importResult.getFailCount() + "条";
            return Result.success(msg, null);

        } catch (Exception e) {
            return Result.fail(500, "文件导入失败：" + e.getMessage());
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取当前登录用户对应的 Student 实体（如果角色是学生且在 student 表中有记录）
     * 非 STUDENT 角色或未关联学生时返回 null
     */
    private Student getCurrentStudent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        User user = userRepository.findByUsername(auth.getName());
        if (user == null) return null;
        return studentRepository.findByStudentId(user.getUsername());
    }

    /**
     * 判断当前用户是否拥有指定角色
     */
    private boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
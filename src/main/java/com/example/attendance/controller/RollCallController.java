package com.example.attendance.controller;

import com.example.attendance.common.Result;
import com.example.attendance.entity.RollCall;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.User;
import com.example.attendance.dao.UserRepository;
import com.example.attendance.service.RollCallService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 点名功能 REST API 控制器
 */
@RestController
@RequestMapping("/rollcall/api")
@RequiredArgsConstructor
public class RollCallController {

    private final RollCallService rollCallService;
    private final UserRepository userRepository;

    /**
     * 随机点名
     * POST /rollcall/random
     */
    @PostMapping("/random")
    public Result randomRollCall(@RequestParam String className) {
        try {
            // 获取当前登录教师姓名
            String teacherName = getCurrentTeacherName();
            if (teacherName == null) {
                return Result.fail("无法获取教师信息，请重新登录");
            }

            RollCall rollCall = rollCallService.randomRollCall(className, teacherName);
            return Result.success(rollCall);
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 获取点名历史记录（分页）
     * GET /rollcall/history
     */
    @GetMapping("/history")
    public Result getHistory(
            @RequestParam(required = false) String className,
            @RequestParam(required = false) String teacherName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<RollCall> history = rollCallService.getRollCallHistory(className, teacherName, page, size);
            return Result.success(history);
        } catch (Exception e) {
            return Result.fail("获取点名历史失败：" + e.getMessage());
        }
    }

    /**
     * 获取所有班级列表
     * GET /rollcall/classes
     */
    @GetMapping("/classes")
    public Result getClassNames() {
        try {
            List<String> classNames = rollCallService.getAllClassNames();
            return Result.success(classNames);
        } catch (Exception e) {
            return Result.fail("获取班级列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取指定班级的学生列表
     * GET /rollcall/students?className=xxx
     */
    @GetMapping("/students")
    public Result getStudentsByClass(@RequestParam String className) {
        try {
            List<Student> students = rollCallService.getStudentsByClass(className);
            return Result.success(students);
        } catch (Exception e) {
            return Result.fail("获取学生列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取最近的点名记录
     * GET /rollcall/recent?limit=5
     */
    @GetMapping("/recent")
    public Result getRecentCalls(@RequestParam(defaultValue = "5") int limit) {
        try {
            List<RollCall> recentCalls = rollCallService.getRecentCalls(limit);
            return Result.success(recentCalls);
        } catch (Exception e) {
            return Result.fail("获取最近点名记录失败：" + e.getMessage());
        }
    }

    /**
     * 获取点名统计
     * GET /rollcall/statistics?className=xxx
     */
    @GetMapping("/statistics")
    public Result getStatistics(@RequestParam(required = false) String className) {
        try {
            Map<String, Object> stats = rollCallService.getRollCallStatistics(className);
            return Result.success(stats);
        } catch (Exception e) {
            return Result.fail("获取统计数据失败：" + e.getMessage());
        }
    }

    /**
     * 获取当前登录教师的姓名
     */
    private String getCurrentTeacherName() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        User user = userRepository.findByUsername(auth.getName());
        if (user == null) {
            return null;
        }
        // 优先使用 realname，如果没有则使用 username
        return user.getRealname() != null ? user.getRealname() : user.getUsername();
    }
}

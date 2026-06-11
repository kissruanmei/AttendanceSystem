package com.example.attendance.controller;

import com.example.attendance.common.Result;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dao.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import com.example.attendance.entity.AttendanceRecord;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.StudentNumber;
import com.example.attendance.entity.User;
import com.example.attendance.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import com.example.attendance.entity.Attendance;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/student")
public class StudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    // 1. 【修复】获取当前登录学生的基本信息（原来是硬编码假数据）
    @GetMapping("/info")
    public Result<Map<String, Object>> studentInfo() {
        // 从 SecurityContext 获取当前登录用户名
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Result.fail("未登录");
        }

        String username = auth.getName();
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return Result.fail("用户不存在");
        }

        // 用 username 作为 studentId 去 student 表查找
        Student student = studentService.getStudentById(username);

        // 组装返回数据
        Map<String, Object> info = new HashMap<>();
        info.put("username", user.getUsername());
        info.put("realname", user.getRealname());
        info.put("role", user.getRole());
        if (student != null) {
            info.put("studentId", student.getStudentId());
            info.put("name", student.getName());
            info.put("className", student.getClassName());
            info.put("age", student.getAge());
        }
        return Result.success(info);
    }

    // 2. 获取课程列表
    @GetMapping("/courses")
    public List<String> studentCourses() {
        return studentService.getStudentCourses();
    }

    // 3. 学生打卡
    @PostMapping("/attendance")
    public String studentAttendance(@RequestBody StudentNumber studentNumber) {
        return studentService.attendance(studentNumber);
    }

    // 4. 根据学号获取学生详细信息 (JPA 实际查询)
    @GetMapping("/info/{studentId}")
    public Result<Student> getStudent(@PathVariable String studentId) {
        Student student = studentService.getStudentById(studentId);
        return Result.success(student);
    }

    // 5. 更新学生信息 — 仅管理员
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/update")
    public Result<String> updateStudentInfo(@RequestBody Student student) {
        studentService.updateStudent(student); // 调用 service 处理 JPA 更新
        return Result.success("更新成功");
    }

    // 6. 获取学生列表 (JPA 实际查询：根据班级)
    @GetMapping("/student/list")
    public Result<List<Student>> getStudentList(
            @RequestParam String className,
            @RequestParam(defaultValue = "1") Integer page
    ) {
        // 现在的逻辑已经由 Service 通过 JPA 从数据库获取，不再是假数据
        List<Student> studentList = studentService.getStudentList(className, page);
        return Result.success(studentList);
    }

    // 7. 更新考勤状态
    @PostMapping("/attendance/update")
    public Result<String> updateAttendanceRecord(@RequestBody AttendanceRecord record) {
        String msg = studentService.updateAttendance(record);
        return Result.success(msg);
    }

    // 8. 创建新学生 — 仅管理员
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create")
    public Result<String> createStudent(@RequestBody Student student) {
        String result = studentService.createStudent(student);
        return Result.success(result);
    }

    // 9. 数据迁移：将 user 表中角色为 STUDENT 的用户同步到 student 表 — 仅管理员
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/migrate")
    public Result<String> migrateStudents() {
        // 1. 查询 user 表中所有角色为 STUDENT 的用户
        List<User> studentUsers = userRepository.findAll().stream()
                .filter(u -> "STUDENT".equals(u.getRole()))
                .toList();

        if (studentUsers.isEmpty()) {
            return Result.fail("user 表中没有 STUDENT 角色的用户");
        }

        // 2. 清空 student 表
        studentRepository.deleteAll();

        // 3. 将 STUDENT 用户写入 student 表
        int count = 0;
        for (User user : studentUsers) {
            Student student = new Student();
            student.setStudentId(user.getUsername());           // 学号 = 用户名
            student.setName(user.getRealname() != null ? user.getRealname() : user.getUsername()); // 姓名
            // className 和 age 暂为空，后续可在学生管理页面补充
            studentRepository.save(student);
            count++;
        }

        return Result.success("迁移完成：已同步 " + count + " 名学生到 student 表");
    }
}
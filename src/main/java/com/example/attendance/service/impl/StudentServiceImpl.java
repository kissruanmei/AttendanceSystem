package com.example.attendance.service.impl;

import com.example.attendance.dao.AttendanceRepository;
import com.example.attendance.dao.StudentRepository; // 确保导入了新创建的接口
import com.example.attendance.entity.Attendance;
import com.example.attendance.entity.AttendanceRecord;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.StudentNumber;
import com.example.attendance.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class StudentServiceImpl implements StudentService {

    @Autowired
    private StudentRepository studentRepository; // 替换原来的 StudentDao
    @Autowired
    private AttendanceRepository attendanceRepository;
    @Override
    public String createStudent(Student student){
        if (student == null || Objects.isNull(student.getStudentId()) || student.getStudentId().trim().isEmpty()) {
            throw new IllegalArgumentException("学号不能为空！");
        }
        // 任务四：使用 JPA 保存到数据库
        studentRepository.save(student);
        return "学生[" + student.getName() + "]创建成功";
    }

    @Override
    public Student getStudentById(String studentId){
        // 使用你在 Repository 中定义的自定义方法
        return studentRepository.findByStudentId(studentId);
    }

    @Override
    public List<String> getStudentCourses() {
        return List.of("Java程序设计", "Spring Boot开发", "数据库原理", "计算机网络");
    }

    @Override
    public void updateStudent(Student student) {
        // JPA 的 save 方法在 ID 存在时会自动执行更新操作
        studentRepository.save(student);
    }

    @Override
    public List<Student> getStudentList(String className, Integer page) {
        // 任务二 & 任务四：不再使用 if-else 模拟，直接从数据库查询
        // 这里实现了“根据班级查询”的任务要求
        return studentRepository.findByClassName(className);
    }

    @Override
    public String updateAttendance(AttendanceRecord record) {
        Student student = studentRepository.findByStudentId(record.getStudentId());
        if (student == null) {
            return "更新失败：找不到学号为 " + record.getStudentId() + " 的学生";
        }
        //创建一个真正的 Attendance 实体对象（对应数据库表）
        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setCourseName(record.getCourseName());
        attendance.setStatus(record.getStatus());
        attendance.setAttendanceTime(LocalDateTime.now());
        attendanceRepository.save(attendance);//调用 JPA 的 save 方法存入 SQL Server
        return String.format(
                "考勤存入数据库成功：学生[%s]，课程[%s]，状态[%s]",
                student.getName(),attendance.getCourseName(),attendance.getStatus()
        );
    }

    @Override
    public String attendance(StudentNumber studentNumber) {
        String num = studentNumber.getStudentNumber();
        // 这里可以增加校验：检查该学号是否存在于 student 表中
        Student student = studentRepository.findByStudentId(num);
        if (student == null) {
            return "打卡失败：找不到学号为 " + num + " 的学生";
        }
        return "学号为 " + num + " 的学生[" + student.getName() + "]打卡成功";
    }
}
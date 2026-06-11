package com.example.attendance.service;

import com.example.attendance.entity.AttendanceRecord;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.StudentNumber;

import java.util.List;

public interface StudentService {
    String createStudent(Student student);
    Student getStudentById(String name);
    List<String> getStudentCourses();
    String attendance(StudentNumber studentNumber);
    void updateStudent(Student student);
    List<Student> getStudentList(String className, Integer page);
    String updateAttendance(AttendanceRecord record);

}

package com.example.attendance.dao;

import com.example.attendance.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    // 1. 对应 Student 类中的 private String className;
    // 注意：必须叫 findByClassName，首字母大写
    List<Student> findByClassName(String className);

    // 2. 对应 Student 类中的 private String studentId;
    // 注意：必须叫 findByStudentId
    Student findByStudentId(String studentId);
}
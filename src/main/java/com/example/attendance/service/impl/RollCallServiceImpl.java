package com.example.attendance.service.impl;

import com.example.attendance.dao.RollCallRepository;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.entity.RollCall;
import com.example.attendance.entity.Student;
import com.example.attendance.service.RollCallService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 点名服务实现类
 */
@Service
@RequiredArgsConstructor
public class RollCallServiceImpl implements RollCallService {

    private final RollCallRepository rollCallRepository;
    private final StudentRepository studentRepository;

    /**
     * 随机点名 - 从指定班级随机抽取一名学生
     */
    @Override
    @Transactional
    public RollCall randomRollCall(String className, String teacherName) {
        // 1. 获取该班级的所有学生
        List<Student> students = studentRepository.findByClassName(className);

        if (students.isEmpty()) {
            throw new RuntimeException("该班级没有学生，无法点名");
        }

        // 2. 随机抽取一名学生
        Random random = new Random();
        int index = random.nextInt(students.size());
        Student selectedStudent = students.get(index);

        // 3. 创建点名记录
        RollCall rollCall = new RollCall();
        rollCall.setStudent(selectedStudent);
        rollCall.setClassName(className);
        rollCall.setTeacherName(teacherName);
        rollCall.setCallTime(LocalDateTime.now());

        // 4. 保存到数据库
        return rollCallRepository.save(rollCall);
    }

    /**
     * 获取点名历史记录（分页）
     */
    @Override
    public Page<RollCall> getRollCallHistory(String className, String teacherName, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "callTime"));

        if (className != null && !className.isEmpty() && teacherName != null && !teacherName.isEmpty()) {
            return rollCallRepository.findByClassNameAndTeacherNameOrderByCallTimeDesc(className, teacherName, pageRequest);
        } else if (className != null && !className.isEmpty()) {
            return rollCallRepository.findByClassNameOrderByCallTimeDesc(className, pageRequest);
        } else if (teacherName != null && !teacherName.isEmpty()) {
            return rollCallRepository.findByTeacherNameOrderByCallTimeDesc(teacherName, pageRequest);
        } else {
            return rollCallRepository.findAll(pageRequest);
        }
    }

    /**
     * 获取指定班级的所有学生
     */
    @Override
    public List<Student> getStudentsByClass(String className) {
        return studentRepository.findByClassName(className);
    }

    /**
     * 获取所有班级名称列表
     */
    @Override
    public List<String> getAllClassNames() {
        List<Student> allStudents = studentRepository.findAll();
        return allStudents.stream()
                .map(Student::getClassName)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * 获取最近的点名记录
     */
    @Override
    public List<RollCall> getRecentCalls(int limit) {
        PageRequest pageRequest = PageRequest.of(0, limit);
        return rollCallRepository.findRecentCalls(pageRequest);
    }

    /**
     * 获取点名统计数据
     */
    @Override
    public Map<String, Object> getRollCallStatistics(String className) {
        Map<String, Object> stats = new HashMap<>();

        List<RollCall> calls;
        if (className != null && !className.isEmpty()) {
            calls = rollCallRepository.findByClassNameOrderByCallTimeDesc(className, PageRequest.of(0, Integer.MAX_VALUE)).getContent();
        } else {
            calls = rollCallRepository.findAll();
        }

        // 总点名次数
        stats.put("totalCalls", calls.size());

        // 按学生统计被点名次数
        Map<String, Long> studentCallCount = calls.stream()
                .filter(rc -> rc.getStudent() != null)
                .collect(Collectors.groupingBy(
                        rc -> rc.getStudent().getName(),
                        Collectors.counting()
                ));
        stats.put("studentCallCount", studentCallCount);

        // 被点名最多的学生
        if (!studentCallCount.isEmpty()) {
            Map.Entry<String, Long> mostCalled = studentCallCount.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .orElse(null);
            if (mostCalled != null) {
                stats.put("mostCalledStudent", mostCalled.getKey());
                stats.put("mostCalledCount", mostCalled.getValue());
            }
        }

        // 今日点名次数
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);
        long todayCalls = calls.stream()
                .filter(rc -> rc.getCallTime() != null && rc.getCallTime().isAfter(todayStart) && rc.getCallTime().isBefore(todayEnd))
                .count();
        stats.put("todayCalls", todayCalls);

        return stats;
    }
}

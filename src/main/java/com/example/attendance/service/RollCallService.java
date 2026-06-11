package com.example.attendance.service;

import com.example.attendance.entity.RollCall;
import com.example.attendance.entity.Student;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;

/**
 * 点名服务接口
 */
public interface RollCallService {

    /**
     * 随机点名 - 从指定班级随机抽取一名学生
     * @param className 班级名称
     * @param teacherName 点名教师姓名
     * @return 点名记录（包含被抽中的学生信息）
     */
    RollCall randomRollCall(String className, String teacherName);

    /**
     * 获取点名历史记录（分页）
     * @param className 班级名称（可选）
     * @param teacherName 教师姓名（可选）
     * @param page 页码
     * @param size 每页大小
     * @return 分页结果
     */
    Page<RollCall> getRollCallHistory(String className, String teacherName, int page, int size);

    /**
     * 获取指定班级的所有学生（用于点名池）
     * @param className 班级名称
     * @return 学生列表
     */
    List<Student> getStudentsByClass(String className);

    /**
     * 获取所有班级名称列表
     * @return 班级名称列表
     */
    List<String> getAllClassNames();

    /**
     * 获取最近的点名记录
     * @param limit 限制条数
     * @return 最近的点名记录列表
     */
    List<RollCall> getRecentCalls(int limit);

    /**
     * 获取点名统计数据
     * @param className 班级名称（可选）
     * @return 统计数据
     */
    Map<String, Object> getRollCallStatistics(String className);
}

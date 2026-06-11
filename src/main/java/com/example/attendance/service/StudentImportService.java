package com.example.attendance.service;

import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dao.UserRepository;
import com.example.attendance.dto.ImportResult;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.User;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.FileInputStream;
import java.io.InputStream;

/**
 * 学生批量导入服务 — 解析 Excel 文件，创建 Student + User 记录
 *
 * 支持 Excel 列格式（与学校教务处导出的格式一致）：
 *   第0列 = 学号
 *   第1列 = 姓名
 *   第2列 = 性别
 *   第3列 = 学院
 *   第4列 = 年级
 *   第5列 = 专业
 *   第6列 = 班级
 */
@Service
public class StudentImportService {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /** 导入学生的默认密码 */
    private static final String DEFAULT_PASSWORD = "123456";

    /**
     * 从 Excel 文件批量导入学生
     * @param filePath Excel 文件完整路径
     * @return 导入结果（成功/跳过/失败条数）
     */
    public ImportResult importFromExcel(String filePath) {
        ImportResult result = new ImportResult(0, 0);

        try (InputStream is = new FileInputStream(filePath);
             Workbook workbook = WorkbookFactory.create(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();

            for (int i = 1; i <= lastRow; i++) { // 从第1行开始（跳过表头）
                Row row = sheet.getRow(i);
                if (row == null) continue;

                try {
                    String studentId = getCellStr(row.getCell(0));
                    String name      = getCellStr(row.getCell(1));
                    String gender    = getCellStr(row.getCell(2));
                    String college   = getCellStr(row.getCell(3));
                    String grade     = getCellStr(row.getCell(4));
                    String major     = getCellStr(row.getCell(5));
                    String className = getCellStr(row.getCell(6));

                    // 学号和姓名不能为空
                    if (!StringUtils.hasText(studentId) || !StringUtils.hasText(name)) {
                        result.incrementFail();
                        continue;
                    }
                    studentId = studentId.trim();
                    name = name.trim();

                    // === 1. 处理 Student 表 ===
                    Student student = studentRepository.findByStudentId(studentId);
                    boolean isNewStudent = (student == null);
                    if (isNewStudent) {
                        student = new Student();
                        student.setStudentId(studentId);
                    }
                    student.setName(name);
                    student.setGender(StringUtils.hasText(gender) ? gender.trim() : null);
                    student.setCollege(StringUtils.hasText(college) ? college.trim() : null);
                    student.setGrade(StringUtils.hasText(grade) ? grade.trim() : null);
                    student.setMajor(StringUtils.hasText(major) ? major.trim() : null);
                    student.setClassName(StringUtils.hasText(className) ? className.trim() : null);

                    studentRepository.save(student);

                    // === 2. 处理 User 表（登录账号） ===
                    User user = userRepository.findByUsername(studentId);
                    if (user == null) {
                        user = new User();
                        user.setUsername(studentId);
                        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
                        user.setRole("STUDENT");
                        user.setStatus("ACTIVE");
                    }
                    // 同步姓名
                    user.setRealname(name);
                    userRepository.save(user);

                    result.incrementSuccess();

                } catch (Exception e) {
                    result.incrementFail();
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Excel 文件读取失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 安全读取单元格字符串值（支持数字、文本、公式等类型）
     */
    private String getCellStr(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                // 学号/年级等纯数字字段：避免输出 "4.2411018E7" 科学计数法
                double num = cell.getNumericCellValue();
                if (num == Math.floor(num) && !Double.isInfinite(num)) {
                    return String.valueOf((long) num);
                }
                return String.valueOf(num);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try {
                    return cell.getStringCellValue().trim();
                } catch (Exception e) {
                    return String.valueOf((long) cell.getNumericCellValue());
                }
            default:
                return "";
        }
    }
}

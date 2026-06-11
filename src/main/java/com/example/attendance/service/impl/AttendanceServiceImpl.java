package com.example.attendance.service.impl;

import com.example.attendance.dao.AttendanceRepository;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dto.ImportResult;
import com.example.attendance.entity.Attendance;
import com.example.attendance.entity.Student;
import com.example.attendance.service.AttendanceService;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Predicate;
import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class AttendanceServiceImpl implements AttendanceService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private StudentRepository studentRepository;


    @Override
    public Page<Attendance> getAttendancesAdvanced(int page, int size, String sortBy, String sortDir,
                                                   String studentNumber, LocalDate startDate, LocalDate endDate, String status) {

        // 1. 修改默认排序兜底字段为 attendanceTime
        String sortProperty = StringUtils.hasText(sortBy) ? sortBy : "attendanceTime";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortProperty));

        Specification<Attendance> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 2. 修改学号查询：通过关联的 student 对象获取学号
            if (StringUtils.hasText(studentNumber)) {
                // 假设 Student 实体类中代表学号的属性名是 studentNumber
                predicates.add(criteriaBuilder.equal(root.get("student").get("studentId"), studentNumber));
            }

            if (StringUtils.hasText(status)) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            // 3. 修改时间查询：字段名改为 attendanceTime，并将 LocalDate 转换为 LocalDateTime
            if (startDate != null) {
                // startDate.atStartOfDay() 会把 2026-04-21 变成 2026-04-21 00:00:00
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("attendanceTime"), startDate.atStartOfDay()));
            }
            if (endDate != null) {
                // endDate.atTime(23, 59, 59) 会把 2026-04-21 变成 2026-04-21 23:59:59
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("attendanceTime"), endDate.atTime(23, 59, 59)));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return attendanceRepository.findAll(spec, pageable);
    }

    /**
     * 从 Excel 文件导入考勤记录
     * 支持 .xls 和 .xlsx 格式
     * Excel 列格式：第0列=学号，第1列=课程名，第2列=考勤时间，第3列=状态
     */
    @Override
    public ImportResult importFromExcel(String filePath) {
        ImportResult result = new ImportResult(0, 0);

        try (InputStream is = new FileInputStream(filePath);
             Workbook workbook = WorkbookFactory.create(is)) {

            Sheet sheet = workbook.getSheetAt(0);

            // 从第1行开始（跳过表头）
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                try {
                    // 读取各列值
                    String studentNo = getCellValue(row.getCell(0));
                    String courseName = getCellValue(row.getCell(1));
                    LocalDateTime attendanceTime = getDateTimeValue(row.getCell(2));
                    String status = getCellValue(row.getCell(3));

                    // 数据验证：学号和课程名不能为空
                    if (!StringUtils.hasText(studentNo) || !StringUtils.hasText(courseName)) {
                        result.incrementFail();
                        continue;
                    }

                    // 通过学号查找学生
                    Student student = studentRepository.findByStudentId(studentNo.trim());
                    if (student == null) {
                        result.incrementFail();
                        continue;
                    }

                    // 构建考勤记录
                    Attendance attendance = new Attendance();
                    attendance.setStudent(student);
                    attendance.setCourseName(courseName.trim());
                    attendance.setAttendanceTime(attendanceTime != null ? attendanceTime : LocalDateTime.now());
                    attendance.setStatus(StringUtils.hasText(status) ? status.trim() : "正常");

                    attendanceRepository.save(attendance);
                    result.incrementSuccess();

                } catch (Exception e) {
                    // 单行解析失败，不中断整个导入
                    result.incrementFail();
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Excel文件读取失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 健壮的单元格读取方法
     * 支持 String、Numeric、Boolean 等类型
     */
    private String getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                // 如果是数字，去除末尾的 .0
                double num = cell.getNumericCellValue();
                if (num == Math.floor(num) && !Double.isInfinite(num)) {
                    return String.valueOf((long) num);
                }
                return String.valueOf(num);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCachedFormulaResultType() == CellType.STRING
                        ? cell.getStringCellValue().trim()
                        : String.valueOf(cell.getNumericCellValue());
            default:
                return "";
        }
    }

    /**
     * 从单元格读取日期时间值
     * 支持 Excel 原生日期格式和常规字符串格式
     */
    private LocalDateTime getDateTimeValue(Cell cell) {
        if (cell == null) {
            return null;
        }

        // 优先判断 Excel 原生日期格式
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            Date date = cell.getDateCellValue();
            return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
        }

        // 尝试字符串解析
        String value = getCellValue(cell);
        if (!StringUtils.hasText(value)) {
            return null;
        }

        try {
            // 尝试常见格式 "yyyy-MM-dd HH:mm:ss"
            return LocalDateTime.parse(value.replace("/", "-"),
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            // 尝试仅日期格式 "yyyy-MM-dd"
            try {
                LocalDate date = LocalDate.parse(value.replace("/", "-"),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                return date.atStartOfDay();
            } catch (Exception ex) {
                return null;
            }
        }
    }
}

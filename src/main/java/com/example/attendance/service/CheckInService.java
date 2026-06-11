package com.example.attendance.service;

import com.example.attendance.dao.AttendanceRepository;
import com.example.attendance.dao.CheckInSessionRepository;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dao.UserRepository;
import com.example.attendance.entity.Attendance;
import com.example.attendance.entity.CheckInSession;
import com.example.attendance.entity.Student;
import com.example.attendance.entity.User;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Base64;

@Service
public class CheckInService {

    @Autowired
    private CheckInSessionRepository sessionRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${app.class-start-time:08:30}")
    private String classStartTimeConfig;

    /**
     * 创建签到会话并生成二维码Base64图片
     * @param courseName 课程名称
     * @param creatorUsername 创建者用户名
     * @param baseUrl 服务器基础URL（用于生成扫码链接）
     * @return 包含会话信息和二维码Base64的DTO
     */
    public SessionWithQR createSession(String courseName, String creatorUsername, String baseUrl) {
        CheckInSession session = new CheckInSession();
        session.setCourseName(courseName);
        session.setCreatorUsername(creatorUsername);
        session.setStatus("ACTIVE");
        // @PrePersist 会自动生成 qrToken, createTime, expireTime
        session = sessionRepository.save(session);

        // 生成二维码内容：扫码后跳转的URL
        String scanUrl = baseUrl + "/checkin/scan/" + session.getQrToken();
        String qrBase64 = generateQRCodeBase64(scanUrl);

        return new SessionWithQR(session, qrBase64);
    }

    /**
     * 根据token获取有效的签到会话
     */
    public CheckInSession getActiveSession(String token) {
        CheckInSession session = sessionRepository.findByQrToken(token)
                .orElse(null);
        if (session == null) {
            return null;
        }
        // 检查是否过期
        if ("ACTIVE".equals(session.getStatus()) &&
                session.getExpireTime() != null &&
                session.getExpireTime().isBefore(LocalDateTime.now())) {
            session.setStatus("EXPIRED");
            sessionRepository.save(session);
            return null;
        }
        return session;
    }

    /**
     * 学生扫码后执行签到
     * @param token 二维码令牌
     * @param username 当前登录用户名
     * @param ip 客户端IP
     * @return 签到结果消息
     */
    public CheckInResult doCheckIn(String token, String username, String ip) {
        // 1. 验证会话有效性
        CheckInSession session = getActiveSession(token);
        if (session == null || !"ACTIVE".equals(session.getStatus())) {
            return CheckInResult.fail("签到二维码已过期或无效，请联系老师重新生成！");
        }

        // 2. 查找学生信息
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return CheckInResult.fail("用户信息不存在！");
        }

        Student student = studentRepository.findByStudentId(username);
        if (student == null) {
            return CheckInResult.fail("当前用户（" + username + "）未在学生信息表中注册，请联系管理员！");
        }

        // 3. 检查是否已经签到过（同一会话同一学生只能签到一次）
        // 通过课程名+学生+时间段来判断
        boolean alreadyCheckedIn = attendanceRepository.findAll(
                (root, query, cb) -> cb.and(
                        cb.equal(root.get("student"), student),
                        cb.equal(root.get("courseName"), session.getCourseName()),
                        cb.between(root.get("attendanceTime"),
                                session.getCreateTime(),
                                session.getExpireTime())
                )).stream().anyMatch(a -> true);

        if (alreadyCheckedIn) {
            return CheckInResult.fail("您已经签到过了，无需重复签到！");
        }

        // 4. 创建考勤记录
        LocalTime now = LocalTime.now();
        LocalTime classStartTime = LocalTime.parse(classStartTimeConfig);

        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setCourseName(session.getCourseName());
        attendance.setIp(ip);
        attendance.setSeatRow((byte) 0); // 扫码签到不填座位
        attendance.setSeatCol((byte) 0);
        attendance.setStatus(now.isAfter(classStartTime) ? "LATE" : "NORMAL");

        attendanceRepository.save(attendance);

        return CheckInResult.success("签到成功！课程：" + session.getCourseName() +
                "，状态：" + attendance.getStatus() +
                "，时间：" + attendance.getAttendanceTime());
    }

    /**
     * 生成二维码Base64图片
     */
    private String generateQRCodeBase64(String content) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, 350, 350);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", bos);
            byte[] imageBytes = bos.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
        } catch (Exception e) {
            throw new RuntimeException("二维码生成失败：" + e.getMessage(), e);
        }
    }

    /**
     * 关闭签到会话
     */
    public void closeSession(String token) {
        CheckInSession session = sessionRepository.findByQrToken(token).orElse(null);
        if (session != null && "ACTIVE".equals(session.getStatus())) {
            session.setStatus("CLOSED");
            sessionRepository.save(session);
        }
    }

    // ========== 内部DTO类 ==========

    /** 创建会话的返回结果 */
    public static class SessionWithQR {
        private final CheckInSession session;
        private final String qrBase64;

        public SessionWithQR(CheckInSession session, String qrBase64) {
            this.session = session;
            this.qrBase64 = qrBase64;
        }

        public CheckInSession getSession() { return session; }
        public String getQrBase64() { return qrBase64; }
        public String getQrToken() { return session.getQrToken(); }
        public String getCourseName() { return session.getCourseName(); }
        public LocalDateTime getCreateTime() { return session.getCreateTime(); }
        public LocalDateTime getExpireTime() { return session.getExpireTime(); }
    }

    /** 签到结果 */
    public static class CheckInResult {
        private final boolean success;
        private final String message;

        private CheckInResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public static CheckInResult success(String message) {
            return new CheckInResult(true, message);
        }

        public static CheckInResult fail(String message) {
            return new CheckInResult(false, message);
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }
}

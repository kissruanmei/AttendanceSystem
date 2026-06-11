package com.example.attendance.controller;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.RequestParam;
import com.example.attendance.dao.UserRepository;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import com.example.attendance.entity.User;
import com.example.attendance.entity.Student;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.Model;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Arrays;
import com.example.attendance.entity.Attendance;
import com.example.attendance.dao.AttendanceRepository;
import com.example.attendance.dao.StudentRepository;
import com.example.attendance.dto.StatisticsDTO;
import com.example.attendance.service.AttendanceStatisticsService;
import com.example.attendance.entity.Student;

/**
 * 专门负责页面跳转的控制器
 * 注意这里用的是 @Controller，而不是 @RestController！
 * 它的返回值代表要寻找的 HTML 文件名。
 */
@Controller
public class PageController {

    // 当浏览器访问 http://localhost:8080/register 时
    @GetMapping("/register")
    public String showRegisterPage() {
        // 返回 "register"，Spring Boot 就会去 templates 目录下找 register.html
        return "register";
    }

    // 当浏览器访问 http://localhost:8080/login 时
    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }

    // 系统首页（仪表盘）
    @GetMapping("/index")
    public String showIndexPage(Model model) {
        boolean isStudent = hasRole("STUDENT");
        Student currentStudent = isStudent ? getCurrentStudent() : null;

        // 最近 5 条考勤记录（STUDENT 只看自己的）
        Pageable recent = PageRequest.of(0, 5);
        Page<Attendance> recentPage;
        if (currentStudent != null) {
            recentPage = attendanceRepository.findAll(
                    (root, query, cb) -> cb.equal(root.get("student"), currentStudent), recent);
        } else {
            recentPage = attendanceRepository.findAll(recent);
        }
        model.addAttribute("recentRecords", recentPage.getContent());

        // 今日考勤统计（STUDENT 只统计自己的）
        LocalDate today = LocalDate.now();
        Specification<Attendance> todaySpec;
        if (currentStudent != null) {
            todaySpec = (root, query, cb) -> cb.and(
                    cb.equal(root.get("student"), currentStudent),
                    cb.between(root.get("attendanceTime"), today.atStartOfDay(), today.atTime(23, 59, 59)));
        } else {
            todaySpec = (root, query, cb) -> cb.between(root.get("attendanceTime"),
                    today.atStartOfDay(), today.atTime(23, 59, 59));
        }
        long todayCount = attendanceRepository.findAll(todaySpec).size();
        model.addAttribute("todayCount", todayCount);

        // 总记录数（STUDENT 只统计自己的）
        long totalCount;
        if (currentStudent != null) {
            totalCount = attendanceRepository.findAll(
                    (root, query, cb) -> cb.equal(root.get("student"), currentStudent)).size();
        } else {
            totalCount = attendanceRepository.count();
        }
        model.addAttribute("totalCount", totalCount);

        // 传递角色信息给前端，用于条件渲染
        model.addAttribute("isStudent", isStudent);
        model.addAttribute("isTeacher", hasRole("TEACHER"));
        model.addAttribute("isAdmin", hasRole("ADMIN"));

        return "index";
    }

    // ... (加在 PageController 类里面) ...
    //处理注册表单并实现跳转
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 处理网页端发来的注册表单
     */
    @PostMapping("/doRegister")
    public String doRegister(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            Model model // Model 是专门用来给 Thymeleaf 网页传数据的信使
    ) {
        // 1. 表单验证：两次密码是否一致？
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的密码不一致！");
            return "register"; // 失败：带着错误信息留在注册页
        }

        // 2. 表单验证：用户名是否被占用了？
        if (userRepository.findByUsername(username) != null) {
            model.addAttribute("error", "该用户名已经被注册！");
            return "register"; // 失败：带着错误信息留在注册页
        }

        // 3. 验证通过，开始保存用户
        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoder.encode(password)); // 别忘了加密！
        newUser.setRole("STUDENT"); // 默认角色
        userRepository.save(newUser);

        // 4. 任务2核心要求：注册成功后跳转到登录页
        // "redirect:" 是 Spring MVC 的魔法口令，意思是让浏览器重新去访问 /login 网址
        return "redirect:/login";
    }// ... (加在 PageController 类里面) ...
    //    网页登录要实现"页面跳转"，我们需要在 PageController.java 里补上处理 Web 表单的逻辑。
    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AttendanceStatisticsService attendanceStatisticsService;

    // 【新增】从配置文件读取课程列表和上课时间，不再硬编码
    @Value("${app.courses:算法分析与设计,计算机网络,概率论与数理统计,大学物理,Javaee开发实践,计算机组成原理,数据库原理与应用,英语文学与当代世界,初级日语,大学物理实验,毛概}")
    private String coursesConfig;

    @Value("${app.class-start-time:08:30}")
    private String classStartTimeConfig;

    @Value("${app.class-end-time:10:10}")
    private String classEndTimeConfig;

    // ==================== 辅助方法 ====================

    /**
     * 获取当前登录用户对应的 Student 实体（如果角色是学生且在 student 表中有记录）
     * 非 STUDENT 角色或未关联学生时返回 null
     */
    private Student getCurrentStudent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        User user = userRepository.findByUsername(auth.getName());
        if (user == null) return null;
        return studentRepository.findByStudentId(user.getUsername());
    }

    /**
     * 判断当前用户是否拥有指定角色
     */
    private boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_" + role));
    }

    /**
     * 处理网页端发来的登录表单
     */
    @PostMapping("/doWebLogin")
    public String doWebLogin(
            @RequestParam String username,
            @RequestParam String password,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        try {
            // 1. 让保安去验证账号密码
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password)
            );

            // 2. 存入上下文（解决 Spring Boot 3.x Session 问题）
            SecurityContextHolder.getContext().setAuthentication(authentication);
            SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
            contextRepository.saveContext(SecurityContextHolder.getContext(), request, response);

            // 3. 检查学生角色是否已关联 Student 记录
            User loginUser = userRepository.findByUsername(username);
            if (loginUser != null && "STUDENT".equals(loginUser.getRole())) {
                Student student = studentRepository.findByStudentId(loginUser.getUsername());
                if (student == null) {
                    // 没有 Student 记录，跳转到完善信息页面
                    return "redirect:/student/register";
                }
            }

            // 3.5 【签到重定向】检查session中是否有扫码签到token
            String checkinToken = (String) request.getSession().getAttribute("CHECKIN_TOKEN");
            if (checkinToken != null && !checkinToken.isEmpty()) {
                // 清除session中的token，跳转到签到确认页
                request.getSession().removeAttribute("CHECKIN_TOKEN");
                return "redirect:/checkin/scan/" + checkinToken;
            }

            // 4. 登录成功，跳转到首页！
            return "redirect:/index";

        } catch (Exception e) {
            // 5. 登录失败（密码错等），带着错误信息滚回登录页
            model.addAttribute("error", "用户名或密码错误！");
            return "login";
        }
    }

    /**
     * 学生管理列表页 (带分页和搜索版) — 仅管理员
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/students")
    public String showStudentList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String keyword, // 【新增】搜索关键字
            Model model) {

        // 1. 组装分页参数
        Pageable pageable = PageRequest.of(page - 1, size);

        // 2. 根据是否有搜索关键字，选择不同的查询方式
        Page<User> userPage;
        if (keyword != null && !keyword.trim().isEmpty()) {
            // 有关键字：按用户名或真实姓名模糊搜索
            userPage = userRepository.findByUsernameContainingOrRealnameContaining(
                    keyword.trim(), keyword.trim(), pageable);
        } else {
            // 无关键字：查询全部
            userPage = userRepository.findAll(pageable);
        }

        // 3. 把分页数据和搜索关键字传给前端
        model.addAttribute("students", userPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("totalElements", userPage.getTotalElements());
        model.addAttribute("keyword", keyword); // 回显搜索关键字

        return "student-list";
    }

    /**
     * 1. 跳转到"新增学生"的表单页面 — 仅管理员
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/student/add")
    public String addStudentPage(Model model) {
        // 课件精髓：传一个空的 User 对象给前端，用来让 Thymeleaf 绑定表单
        model.addAttribute("user", new User());
        return "student-form";
    }

    /**
     * 2. 接收表单数据并保存到数据库 — 仅管理员
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/student/save")
    public String saveStudent(@ModelAttribute User user) {
        // 后台管理员新增学生时，一般只填学号和姓名，密码给个默认的（比如 123456），并加密
        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode("123456"));
        }

        // 默认赋予学生角色
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("STUDENT");
        }

        // 保存进数据库
        userRepository.save(user);

        // 保存成功后，重定向回学生列表页，刷新数据！
        return "redirect:/students";
    }

    // ... 追加在 PageController 类内部 ...

    /**
     * 3. 跳转到"编辑学生"页面 — 仅管理员
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/student/edit/{id}")
    public String editStudentPage(@PathVariable Long id, Model model) {
        // 1. 根据前端传来的 id，去数据库里把这个学生查出来
        // (用 orElse 防止查不到报错)
        User user = userRepository.findById(id).orElse(new User());

        // 2. 把查出来的真实用户数据装进 model 里
        model.addAttribute("user", user);

        // 3. 复用我们上一步写的表单页面！
        // 因为这次传过去的 user 是有数据的，Thymeleaf 会自动把数据填进框里
        return "student-form";
    }

    /**
     * 4. 删除学生 — 仅管理员
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/student/delete/{id}")
    public String deleteStudent(@PathVariable Long id) {
        // 直接调用 JPA 提供的自带方法，根据 ID 物理删除
        userRepository.deleteById(id);

        // 删除完成后，重新刷新回列表页
        return "redirect:/students";
    }

    /**
     * 1. 进入打卡页面
     */
    @GetMapping("/attendance/checkIn")
    public String checkInPage(Model model) {
        // 【修复】从配置文件读取课程列表，不再硬编码
        List<String> courses = Arrays.asList(coursesConfig.split(","));
        model.addAttribute("courses", courses);

        // 【新增】传递当前登录用户名给前端
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            model.addAttribute("currentUsername", auth.getName());
        }

        return "attendance-check-in";
    }

    /**
     * 2. 处理打卡提交（含自动判断迟到）
     */
    @PostMapping("/attendance/checkIn")
    public String doCheckIn(
            @RequestParam String courseName,
            @RequestParam Byte seatRow,
            @RequestParam Byte seatCol,
            @RequestParam String checkType, // 👈 新增：区分是签到还是签退
            HttpServletRequest request,
            RedirectAttributes redirectAttributes // 👈 新增：用于页面跳转带提示信息
    ) {
        LocalTime now = LocalTime.now();
        // 【修复】从配置文件读取上课/下课时间，不再硬编码
        LocalTime classStartTime = LocalTime.parse(classStartTimeConfig);
        LocalTime classEndTime = LocalTime.parse(classEndTimeConfig);

        Attendance attendance = new Attendance();
        attendance.setCourseName(courseName);
        attendance.setSeatRow(seatRow);
        attendance.setSeatCol(seatCol);
        attendance.setIp(request.getRemoteAddr());

        // 【修复】从 SecurityContext 获取当前登录用户，关联到考勤记录
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String currentUsername = auth.getName();
            User currentUser = userRepository.findByUsername(currentUsername);
            if (currentUser != null) {
                // 用 username 作为 studentId 去 student 表查找对应学生
                Student student = studentRepository.findByStudentId(currentUser.getUsername());
                if (student != null) {
                    attendance.setStudent(student);
                } else {
                    // 当前登录用户在 student 表中没有对应记录，给出警告
                    redirectAttributes.addFlashAttribute("errorMsg",
                            "打卡失败：当前用户（" + currentUsername + "）未在学生信息表中注册，请联系管理员！");
                    return "redirect:/attendance/checkIn";
                }
            }
        }

        if ("IN".equals(checkType)) {
            // === 签到逻辑（已移除时间限制，任何时间均可打卡）===
            // 迟到判定：晚于上课时间打卡标记为 LATE
            attendance.setStatus(now.isAfter(classStartTime) ? "LATE" : "NORMAL");

        } else {
            // === 签退逻辑 (实现早退) ===
            // 没到下课时间就跑路，算早退！
            attendance.setStatus(now.isBefore(classEndTime) ? "EARLY" : "NORMAL");
        }

        // 保存进数据库
        attendanceRepository.save(attendance);

        // 成功提示！
        redirectAttributes.addFlashAttribute("successMsg", "打卡成功！当前记录状态：" + attendance.getStatus());
        return "redirect:/attendance/list"; // 成功后跳回列表页看结果
    }
    /**
     * 3. 考勤记录列表页面 (带多条件筛选与分页)
     */
    @GetMapping("/attendance/list")
    public String list(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) String timeRange,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        // === 快捷时间筛选逻辑 ===
        LocalDate today = LocalDate.now();
        if (timeRange != null && !timeRange.isEmpty()) {
            if ("today".equals(timeRange)) {
                startDate = today.toString();
                endDate = today.toString();
            } else if ("week".equals(timeRange)) {
                startDate = today.with(java.time.DayOfWeek.MONDAY).toString();
                endDate = today.with(java.time.DayOfWeek.SUNDAY).toString();
            } else if ("month".equals(timeRange)) {
                startDate = today.withDayOfMonth(1).toString();
                endDate = today.withDayOfMonth(today.lengthOfMonth()).toString();
            }
        }

        // 用 final 变量接值，供 lambda 捕获
        final String finalStartDate = startDate;
        final String finalEndDate = endDate;
        final String finalCourseName = courseName;
        final String finalStatus = status;

        // 构建动态查询条件
        Specification<Attendance> spec = (root, query, cb) -> cb.conjunction();

        // 【权限控制】STUDENT 只能查看自己的考勤记录
        Student currentStudent = getCurrentStudent();
        if (currentStudent != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("student"), currentStudent));
        }

        if (finalCourseName != null && !finalCourseName.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("courseName"), finalCourseName));
        }

        if (finalStartDate != null && !finalStartDate.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("attendanceTime"), LocalDate.parse(finalStartDate).atStartOfDay()));
        }
        if (finalEndDate != null && !finalEndDate.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("attendanceTime"), LocalDate.parse(finalEndDate).atTime(23, 59, 59)));
        }
        if (finalStatus != null && !finalStatus.isEmpty()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), finalStatus));
        }

        // 分页查询（前端从第1页开始，JPA从第0页开始）
        Pageable pageable = PageRequest.of(page - 1, size);
        Page<Attendance> resultPage = attendanceRepository.findAll(spec, pageable);

        // 传数据给前端
        model.addAttribute("records", resultPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", resultPage.getTotalPages());
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("status", status);
        model.addAttribute("courseName", courseName);
        model.addAttribute("timeRange", timeRange);

        return "attendance-list";
    }

    /**
     * 文件上传页面 — 仅教师和管理员
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @GetMapping("/attendance/upload")
    public String uploadPage() {
        return "attendance-upload";
    }

    /**
     * 考勤统计页面
     * STUDENT 角色只能查看自己的统计，TEACHER/ADMIN 可以查看任意学生
     */
    @GetMapping("/attendance/statistics")
    public String statisticsPage(
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Model model) {

        // 【权限控制】STUDENT 角色强制使用自己的学号
        boolean isStudent = hasRole("STUDENT");
        if (isStudent) {
            Student currentStudent = getCurrentStudent();
            if (currentStudent != null) {
                studentNo = currentStudent.getStudentId();
            }
        }

        if (studentNo != null && !studentNo.isEmpty()
                && startDate != null && !startDate.isEmpty()
                && endDate != null && !endDate.isEmpty()) {

            // 通过学号查找学生
            Student student = studentRepository.findByStudentId(studentNo.trim());
            if (student == null) {
                model.addAttribute("errorMessage", "未找到学号为 " + studentNo + " 的学生");
            } else {
                StatisticsDTO statistics = attendanceStatisticsService.getStatistics(
                        student.getId(),
                        LocalDate.parse(startDate),
                        LocalDate.parse(endDate)
                );
                model.addAttribute("statistics", statistics);
            }
        }

        model.addAttribute("studentNo", studentNo);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("isStudent", isStudent);

        return "attendance-statistics";
    }

    /**
     * 数据迁移页面 — 仅管理员
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/migrate")
    public String migratePage() {
        return "migrate";
    }

    /**
     * 初始化管理员页面（无需登录）
     */
    @GetMapping("/setup")
    public String setupPage() {
        return "setup";
    }

    /**
     * 点名功能页面 — 教师和管理员可用
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @GetMapping("/rollcall")
    public String rollCallPage(Model model) {
        // 传递当前登录用户名给前端
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            User currentUser = userRepository.findByUsername(auth.getName());
            if (currentUser != null) {
                model.addAttribute("teacherName", currentUser.getRealname() != null ? currentUser.getRealname() : currentUser.getUsername());
            }
        }
        return "roll-call";
    }

    /**
     * 点名历史记录页面 — 教师和管理员可用
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @GetMapping("/rollcall/history")
    public String rollCallHistoryPage() {
        return "roll-call-history";
    }

    /**
     * 学生信息完善页面 — 首次登录的学生
     */
    @GetMapping("/student/register")
    public String studentRegisterPage(Model model) {
        // 获取当前登录用户名
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            model.addAttribute("username", auth.getName());
        }

        // 获取已有的班级列表（从 Student 表中动态获取）
        List<String> classNames = studentRepository.findAll().stream()
                .map(Student::getClassName)
                .filter(name -> name != null && !name.isEmpty())
                .distinct()
                .sorted()
                .collect(java.util.stream.Collectors.toList());

        // 如果没有班级数据，提供一些默认选项
        if (classNames.isEmpty()) {
            classNames = Arrays.asList("计科2401", "计科2402", "计科2403", "软工2401", "网络2401", "2024级人工智能");
        }

        model.addAttribute("classNames", classNames);
        return "student-register";
    }

    /**
     * 处理学生信息完善表单提交
     */
    @PostMapping("/student/register")
    public String doStudentRegister(
            @RequestParam String studentId,
            @RequestParam String name,
            @RequestParam String className,
            @RequestParam(required = false) Integer age,
            Model model,
            RedirectAttributes redirectAttributes) {

        // 检查学号是否已被占用
        Student existingStudent = studentRepository.findByStudentId(studentId);
        if (existingStudent != null) {
            model.addAttribute("error", "该学号已被注册！");
            model.addAttribute("username", studentId);
            return "student-register";
        }

        // 创建新的 Student 记录
        Student newStudent = new Student();
        newStudent.setStudentId(studentId);
        newStudent.setName(name);
        newStudent.setClassName(className);
        newStudent.setAge(age);

        studentRepository.save(newStudent);

        redirectAttributes.addFlashAttribute("successMsg", "学生信息完善成功！欢迎使用考勤系统。");
        return "redirect:/index";
    }

    // ==================== 学生批量导入 ====================

    @Autowired
    private com.example.attendance.service.StudentImportService studentImportService;

    @Value("${file.upload-dir}")
    private String studentUploadDir;

    /**
     * 学生批量导入页面 — 教师和管理员可用
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @GetMapping("/student/import")
    public String studentImportPage() {
        return "student-import";
    }

    /**
     * 处理学生Excel文件上传并批量导入
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @PostMapping("/student/import")
    public String doStudentImport(
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            RedirectAttributes redirectAttributes) {

        // 1. 校验文件
        if (file == null || file.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMsg", "请选择要上传的Excel文件！");
            return "redirect:/student/import";
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !(originalFilename.endsWith(".xls") || originalFilename.endsWith(".xlsx"))) {
            redirectAttributes.addFlashAttribute("errorMsg", "仅支持 .xls 或 .xlsx 格式的 Excel 文件！");
            return "redirect:/student/import";
        }

        try {
            // 2. 保存文件到上传目录
            java.io.File dir = new java.io.File(studentUploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String savedName = java.util.UUID.randomUUID() + "_" + originalFilename;
            java.io.File savedFile = new java.io.File(dir, savedName);
            file.transferTo(savedFile);

            // 3. 调用导入服务
            com.example.attendance.dto.ImportResult result = studentImportService.importFromExcel(savedFile.getAbsolutePath());

            String msg = "导入完成！成功 " + result.getSuccessCount() + " 条";
            if (result.getFailCount() > 0) {
                msg += "，失败 " + result.getFailCount() + " 条";
            }
            redirectAttributes.addFlashAttribute("successMsg", msg);

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMsg", "导入失败：" + e.getMessage());
        }

        return "redirect:/student/import";
    }
}

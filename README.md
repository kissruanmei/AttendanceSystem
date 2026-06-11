
# 🎓 西南财经大学智慧考勤管理系统

基于 Spring Boot + Thymeleaf + Bootstrap 构建的课堂考勤管理系统，支持二维码扫码签到、随机点名、学生批量导入、考勤记录管理、Excel 批量导入导出、角色权限控制等功能。

---

## 🚀 快速开始（5 分钟部署）

### 第一步：下载

从本仓库 `release/` 目录下载以下两个文件：
- `attendance-0.0.1-SNAPSHOT.jar` — 打包好的可运行 JAR（含全部依赖）
- `start.sh` — 一键启动脚本

### 第二步：上传到服务器

```bash
# 将两个文件上传到云服务器的 /root 目录
scp release/attendance-0.0.1-SNAPSHOT.jar root@你的公网IP:/root/
scp release/start.sh root@你的公网IP:/root/
```

### 第三步：配置并启动

```bash
# SSH 登录服务器
ssh root@你的公网IP

# 1. 安装 Java 17（如未安装）
dnf install -y java-17-openjdk

# 2. 安装并配置 MySQL 8.0（如未安装）
dnf install -y mysql-server
systemctl start mysqld

# 3. 创建数据库
mysql -u root -p
CREATE DATABASE attendance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'attendance_user'@'localhost' IDENTIFIED BY 'Att@2024!Secure';
GRANT ALL PRIVILEGES ON attendance.* TO 'attendance_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;

# 4. 编辑 start.sh，将 PUBLIC_IP 改成你的公网 IP
vi start.sh

# 5. 启动
chmod +x start.sh
./start.sh
```

### 第四步：开始使用

1. 浏览器访问 `http://你的公网IP:8080/setup` → 创建管理员账号
2. 访问 `http://你的公网IP:8080/login` → 登录系统
3. 导入学生名单 → 发起签到 → 开始考勤！

> 📖 更详细的部署教程请参阅下方的「运行方式」章节，或 `部署指南.md` / `宝塔部署指南.md`。

---

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 4.0.4、Spring Security 6 |
| 数据持久化 | Spring Data JPA + Hibernate |
| 数据库 | Microsoft SQL Server（本地开发）/ MySQL 8.0（云部署） |
| 模板引擎 | Thymeleaf + Thymeleaf Spring Security 集成 |
| 前端样式 | Bootstrap 5.3.0（WebJars） |
| Excel 处理 | Apache POI 5.2.3 |
| 二维码生成 | Google ZXing 3.5.3 |
| 构建工具 | Maven |
| 开发工具 | Lombok |

---

## 功能特性

### 1. 用户认证与权限管理 🔐

- **用户注册 / 登录**：支持 Web 表单和 REST API 两种方式，密码使用 BCrypt 加密存储
- **三种角色**：学生（STUDENT）、教师（TEACHER）、管理员（ADMIN）
- **权限隔离**：基于 Spring Security 的 URL 级别控制 + `@PreAuthorize` 方法级别注解，不同角色看到不同页面和操作
- **初始设置**：首次部署可通过 `/setup` 页面创建管理员账户，无需手动操作数据库
- **学生信息完善**：首次登录的学生需补全学号、姓名、班级等信息

### 2. 考勤打卡 📋

- 学生选择课程后进行签到 / 签退（已移除打卡时间窗口限制，任意时段均可测试）
- **自动判定状态**：正常（NORMAL）、迟到（LATE，晚于上课时间签到）、早退（EARLY，早于下课时间签退）
- 自动记录座位号和客户端 IP 地址
- 登录用户自动关联学生身份，安全可靠

**使用方式**：登录后点击「📋 考勤打卡」→ 选择课程和签到/签退类型 → 输入座位号 → 提交

### 3. 二维码扫码签到 📱

- 教师/管理员可在课堂上发起签到，系统实时生成二维码
- 二维码展示在大屏幕上，学生使用手机扫码
- 扫码后自动跳转登录页面，登录后即可一键确认签到
- 支持局域网内手机扫码测试（自动检测本机局域网IP）
- 签到会话有效期为 30 分钟，支持教师手动关闭
- 同一会话中同一学生只能签到一次，防止重复签到
- 迟到自动标记（晚于上课时间签到 → LATE）

**使用方式**：教师 → 「📱 发起签到」→ 选择课程 → 生成二维码 → 投屏展示

### 4. 随机点名 🎯

- 教师/管理员可使用随机点名功能
- 支持按班级筛选学生，点名前显示滚动动画特效
- 点名记录自动保存到数据库，支持查看点名历史和统计
- 可查看每位学生的点到/未到次数及出勤率

**使用方式**：教师 → 「🎯 随机点名」→ 选择班级 → 开始点名

### 5. 学生批量导入 📥

- 教师/管理员可通过上传 Excel 文件批量导入学生信息
- 支持学校教务处导出的标准学生名单格式（学号、姓名、性别、学院、年级、专业、班级）
- 自动创建学生档案 + 登录账号（用户名 = 学号，初始密码 = 123456）
- 幂等设计：重复导入不会创建重复记录，只会更新信息

**使用方式**：管理员/教师 → 「📋 导入学生」→ 选择 Excel 文件 → 上传

### 6. 考勤记录查询 🔍

- **多条件筛选**：课程名称、日期范围、考勤状态、快捷时间筛选（今天 / 本周 / 本月）
- 分页展示，支持排序
- 学生只能查看自己的记录，教师和管理员可查看所有记录

**使用方式**：登录后 → 「📋 考勤记录」

### 7. 数据导入导出 📊

- **考勤 Excel 导入**：支持 `.xls` / `.xlsx` 文件批量导入考勤记录，自动解析学号、课程、时间、状态
- **CSV 导出**：按筛选条件导出考勤记录为 CSV，UTF-8 BOM 编码确保 Excel 打开中文不乱码。STUDENT 仅导出本人记录，TEACHER/ADMIN 可导出所有

**使用方式**：教师/管理员 → 「📋 考勤记录」→ 筛选 → 导出 CSV / 「📤 导入考勤」上传 Excel

### 8. 考勤统计 📈

- 按学生统计：总打卡次数、正常次数、迟到次数、缺勤次数、出勤率
- 支持自定义日期范围
- 学生只能查看自己的统计，教师和管理员可查看任意学生

**使用方式**：教师 → 「📊 考勤统计」→ 输入学号和日期范围 → 查看

### 9. 用户管理 👥（管理员专属）

- 用户列表分页展示，支持关键字搜索（按用户名/真实姓名）
- 新增 / 编辑 / 删除用户信息
- 新增用户默认密码 `123456`，默认角色为学生

### 10. 数据迁移工具 🔄（管理员专属）

- 将 `user` 表中角色为 STUDENT 的用户同步到 `student` 表
- 解决用户表与学生表之间的逻辑关联问题

### 11. 首页仪表盘 📌

- 今日打卡统计、总记录数
- 最近 5 条考勤记录概览
- 根据角色动态展示不同内容

---

## 项目结构

```
attendance/
├── pom.xml
├── README.md
├── start.sh                                   # 云服务器一键启动脚本
├── 部署指南.md                                # 云服务器部署指南（命令行方式）
├── 宝塔部署指南.md                            # 云服务器部署指南（宝塔面板方式）
├── release/                                   # 打包好的可运行文件
│   ├── attendance-0.0.1-SNAPSHOT.jar          #   Spring Boot 可运行 JAR（~81MB）
│   └── start.sh                               #   一键启动脚本
│
├── src/main/java/com/example/attendance/
│   ├── AttendanceSystemApplication.java       # 启动入口
│   │
│   ├── common/
│   │   └── Result.java                        # 统一 JSON 响应封装 {code, msg, data}
│   │
│   ├── config/
│   │   ├── SecurityConfig.java                # Spring Security 配置（URL 权限、BCrypt、角色规则）
│   │   └── GlobalExceptionHandler.java        # 全局异常处理（文件大小超限等）
│   │
│   ├── controller/
│   │   ├── PageController.java                # 页面跳转 + 表单处理（@Controller）
│   │   ├── AttendanceController.java          # 考勤相关 REST API（@RestController）
│   │   ├── StudentController.java             # 学生相关 REST API（@RestController）
│   │   ├── UserController.java                # 用户相关 REST API（@RestController）
│   │   ├── CheckInController.java             # 二维码签到控制器（@Controller）
│   │   └── RollCallController.java            # 随机点名控制器（@RestController）
│   │
│   ├── dao/
│   │   ├── AttendanceRepository.java          # 考勤记录 JPA 仓库（支持 Specification 动态查询）
│   │   ├── StudentRepository.java             # 学生 JPA 仓库
│   │   ├── UserRepository.java                # 用户 JPA 仓库
│   │   ├── RollCallRepository.java            # 点名记录 JPA 仓库
│   │   ├── CheckInSessionRepository.java      # 签到会话 JPA 仓库
│   │   └── UserDao.java                       # 用户 JdbcTemplate DAO（遗留接口）
│   │
│   ├── dto/
│   │   ├── ImportResult.java                  # Excel 导入结果（成功 / 失败条数）
│   │   └── StatisticsDTO.java                 # 考勤统计 DTO
│   │
│   ├── entity/
│   │   ├── User.java                          # 用户实体 → [user] 表
│   │   ├── Student.java                       # 学生实体 → student 表
│   │   ├── Attendance.java                    # 考勤记录实体 → attendance 表
│   │   ├── CheckInSession.java                # 签到会话实体 → checkin_session 表
│   │   ├── RollCall.java                      # 点名记录实体 → roll_call 表
│   │   ├── AttendanceRecord.java              # 考勤更新请求 DTO（非 JPA 实体）
│   │   └── StudentNumber.java                 # 学号请求 DTO（非 JPA 实体）
│   │
│   └── service/
│       ├── AttendanceService.java             # 考勤服务接口
│       ├── AttendanceStatisticsService.java   # 考勤统计服务
│       ├── CheckInService.java                # 二维码签到服务
│       ├── RollCallService.java               # 随机点名服务接口
│       ├── StudentImportService.java          # 学生批量导入服务
│       ├── StudentService.java                # 学生服务接口
│       ├── UserService.java                   # 用户服务接口
│       └── impl/
│           ├── AttendanceServiceImpl.java      # 考勤服务实现（高级查询 + Excel 导入）
│           ├── RollCallServiceImpl.java        # 随机点名服务实现
│           ├── StudentServiceImpl.java         # 学生服务实现（CRUD + 考勤操作）
│           ├── UserServiceImpl.java            # 用户服务实现
│           └── CustomUserDetailsService.java   # Spring Security 用户认证适配器
│
└── src/main/resources/
    ├── application.properties                 # 本地开发配置（SQL Server）
    ├── application-cloud.properties           # 云部署配置（MySQL，通过 profile 激活）
    └── templates/
        ├── fragments/navbar.html              # 公共导航栏（按角色显示不同菜单）
        ├── index.html                         # 首页仪表盘
        ├── login.html                         # 登录页
        ├── register.html                      # 注册页
        ├── setup.html                         # 初始管理员创建页
        ├── attendance-check-in.html           # 考勤打卡页
        ├── attendance-list.html               # 考勤记录列表页
        ├── attendance-upload.html             # Excel 考勤导入页
        ├── attendance-statistics.html         # 考勤统计页
        ├── checkin-create.html                # 发起二维码签到页（教师/管理员）
        ├── checkin-qrcode.html                # 二维码展示页
        ├── checkin-confirm.html               # 学生签到确认页（扫码后）
        ├── checkin-expired.html               # 签到链接过期提示页
        ├── roll-call.html                     # 随机点名页
        ├── roll-call-history.html             # 点名历史页
        ├── student-list.html                  # 用户管理列表页
        ├── student-form.html                  # 用户编辑表单页
        ├── student-register.html              # 学生信息完善页
        ├── student-import.html                # 学生批量导入页
        ├── migrate.html                       # 数据迁移页
        └── error.html                         # 错误页
```

---

## 数据库设计

### User 表（`[user]` — SQL Server / `user` — MySQL）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| username | String | 用户名/学号（唯一） |
| password | String | 密码（BCrypt 加密） |
| real_name | String | 真实姓名 |
| role | String | 角色：STUDENT / TEACHER / ADMIN |
| phone | String | 手机号 |
| email | String | 邮箱 |
| status | String | 状态，默认 ACTIVE |

### Student 表（`student`）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| student_id | String | 学号（唯一，与 User.username 对应） |
| name | String | 姓名 |
| class_name | String | 班级 |
| age | Integer | 年龄 |
| gender | String | 性别 |
| college | String | 学院 |
| grade | String | 年级 |
| major | String | 专业 |

### Attendance 表（`attendance`）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| student_id | Long | 外键，关联 Student |
| course_name | String | 课程名称 |
| attendance_time | LocalDateTime | 考勤时间 |
| status | String | 状态：NORMAL / LATE / EARLY |
| seat_row | Byte | 座位行号 |
| seat_col | Byte | 座位列号 |
| ip | String | 客户端 IP 地址 |
| create_time | LocalDateTime | 记录创建时间 |

### CheckInSession 表（`checkin_session`）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| course_name | String | 课程名称 |
| creator_username | String | 发起签到的教师用户名 |
| qr_token | String | 二维码唯一令牌（UUID，32位） |
| create_time | LocalDateTime | 会话创建时间 |
| expire_time | LocalDateTime | 过期时间（默认创建后30分钟） |
| status | String | ACTIVE / EXPIRED / CLOSED |

### RollCall 表（`roll_call`）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| student_id | Long | 外键，关联 Student |
| student_name | String | 学生姓名 |
| student_number | String | 学号 |
| class_name | String | 班级 |
| result | String | 点名结果：PRESENT / ABSENT |
| caller_username | String | 执行点名操作的教师 |
| call_time | LocalDateTime | 点名时间 |

> User 表与 Student 表通过 `username = student_id` 逻辑关联；Attendance 表通过外键 `student_id` 关联 Student 表。

---

## 运行方式

### 环境要求

- JDK 17+
- Maven 3.6+（仅源码编译需要）
- 数据库（二选一）：
  - **本地开发**：Microsoft SQL Server（localhost:1433）
  - **云部署**：MySQL 8.0

### 方式一：使用预编译 JAR（推荐，无需 Maven）

```bash
# 1. 下载 release/ 目录中的 JAR 和 start.sh
# 2. 确保已安装 JDK 17 和 MySQL 8.0
# 3. 修改 start.sh 中的 PUBLIC_IP
# 4. 启动
chmod +x start.sh
./start.sh
```

### 方式二：本地开发（源码编译运行）

1. **创建数据库**

   在 SQL Server 中创建数据库 `attendance_system`

2. **修改配置**

   编辑 `src/main/resources/application.properties`：
   ```properties
   spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=attendance_system;encrypt=false;trustServerCertificate=true
   spring.datasource.username=sa
   spring.datasource.password=your_password
   ```

3. **启动项目**

   ```bash
   mvn spring-boot:run
   ```

4. **访问系统**

   浏览器打开 `http://localhost:8080/login`

### 方式三：源码打包部署

```bash
# 在项目根目录执行
mvn clean package -DskipTests

# JAR 生成在 target/ 目录下
# 配合 start.sh 部署到服务器即可
```

### 云服务器部署详细步骤

项目支持一键部署到云服务器（阿里云、腾讯云等），自动切换为 MySQL 数据库。

**关键文件说明**：
- `start.sh` — 一键启动脚本（自动激活 cloud profile，切换 MySQL）
- `application-cloud.properties` — 云部署配置（MySQL 连接、HikariCP 连接池等）
- `部署指南.md` — 详细的命令行部署指南（含每一步截图说明）
- `宝塔部署指南.md` — 使用宝塔面板的部署指南（适合不熟悉命令行的用户）

**简要部署流程**：

```bash
# 1. 安装 JDK 17 和 MySQL 8.0
dnf install -y java-17-openjdk mysql-server
systemctl start mysqld
systemctl enable mysqld

# 2. 初始化 MySQL
mysql_secure_installation

# 3. 创建数据库和用户
mysql -u root -p
CREATE DATABASE attendance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'attendance_user'@'localhost' IDENTIFIED BY 'Att@2024!Secure';
GRANT ALL PRIVILEGES ON attendance.* TO 'attendance_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;

# 4. 上传 JAR 和 start.sh
scp release/attendance-0.0.1-SNAPSHOT.jar root@你的公网IP:/root/
scp release/start.sh root@你的公网IP:/root/

# 5. 修改 start.sh 中的 PUBLIC_IP
# 6. 阿里云控制台安全组放行 8080 端口
# 7. 服务器防火墙放行 8080
firewall-cmd --add-port=8080/tcp --permanent
firewall-cmd --reload

# 8. 启动
chmod +x start.sh
./start.sh
```

启动成功后访问：
- 创建管理员：`http://你的公网IP:8080/setup`
- 登录系统：`http://你的公网IP:8080/login`

---

## 二维码签到测试指南

### 本机模拟测试（最快）

1. 教师登录 → 「📱 发起签到」 → 服务器地址保持 `http://localhost:8080` → 选择课程 → 生成二维码
2. 右键二维码图片复制地址 → 打开无痕/隐私窗口 → 粘贴地址
3. 学生账号登录 → 确认签到

### 局域网手机扫码测试

1. 教师登录 → 「📱 发起签到」
2. 点击「📡」按钮切换到电脑的局域网 IP（如 `http://192.168.1.100:8080`）
3. 确保手机和电脑连接同一 WiFi
4. 生成二维码 → 手机扫码 → 登录 → 确认签到

### 公网扫码（生产环境）

1. 教师登录 → 「📱 发起签到」
2. 服务器地址应为公网 IP（绿色按钮），手机任何网络均可扫码
3. 生成二维码 → 投屏展示 → 学生扫码 → 登录 → 确认签到

---

## 角色权限说明

| 功能 | 学生 | 教师 | 管理员 |
|------|:----:|:----:|:------:|
| 考勤打卡（签到/签退） | ✅ | ✅ | ✅ |
| 二维码扫码签到 | ✅ | — | — |
| 发起二维码签到 | ❌ | ✅ | ✅ |
| 随机点名 | ❌ | ✅ | ✅ |
| 查看自己的考勤记录 | ✅ | ✅ | ✅ |
| 查看所有考勤记录 | ❌ | ✅ | ✅ |
| 查看自己的考勤统计 | ✅ | ✅ | ✅ |
| 查看任意学生统计 | ❌ | ✅ | ✅ |
| Excel 导入考勤记录 | ❌ | ✅ | ✅ |
| Excel 批量导入学生 | ❌ | ✅ | ✅ |
| CSV 导出考勤记录 | ✅（仅本人） | ✅ | ✅ |
| 用户管理（增删改查） | ❌ | ❌ | ✅ |
| 数据迁移工具 | ❌ | ❌ | ✅ |
| 初始管理员设置 | ✅ | ✅ | ✅ |

---

## 默认配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| 服务器端口 | 8080 | Spring Boot 默认，可通过 `--server.port=` 修改 |
| 上课时间 | 08:30 | 迟到判定基准（`app.class-start-time`） |
| 下课时间 | 10:10 | 早退判定基准（`app.class-end-time`） |
| 签到会话有效期 | 30 分钟 | 二维码过期时间 |
| 默认课程 | 11 门（见下方列表） | 配置键 `app.courses` |
| 新用户默认密码 | 123456 | 建议首次登录后修改 |
| 文件上传限制 | 单文件 10MB / 请求 50MB | 可在配置文件中修改 |
| 文件上传目录 | `D:/uploads/` (Win) / `/tmp/uploads/` (Linux) | 环境变量 `FILE_UPLOAD_DIR` 可覆盖 |
| 服务器地址 | `http://localhost:8080` | 配置键 `app.base-url`，部署时必须改公网IP |
| 数据库（本地） | SQL Server | 默认 profile |
| 数据库（云部署） | MySQL 8.0 | cloud profile |

**默认课程列表**：

算法分析与设计、计算机网络、概率论与数理统计、大学物理、Javaee开发实践、计算机组成原理、数据库原理与应用、英语文学与当代世界、初级日语、大学物理实验、毛概

**默认班级列表**（首次使用时的备选项）：

计科2401、计科2402、计科2403、软工2401、网络2401、2024级人工智能

> 💡 班级列表和课程列表均可通过配置文件或导入数据动态扩展。

---

## 致谢

在项目完成过程中，感谢以下支持：

- 周峰
- [Claude Code](https://claude.ai/code)
- MimoV2Pro
- Gemini 3.1 Pro
- 豆包

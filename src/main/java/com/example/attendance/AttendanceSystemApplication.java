package com.example.attendance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
@SpringBootApplication
//主程序入口
public class AttendanceSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(AttendanceSystemApplication.class, args);
    }
}
//控制器
@RestController
class HelloController {
    @GetMapping("/hello")
    public String sayHello() {
        return "欢迎来到班级考勤系统！";
    }
    @PostMapping("/submit")
    public String submitData() {
        return "数据已提交！";
    }
}

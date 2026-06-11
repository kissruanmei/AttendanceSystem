package com.example.attendance.controller;

import com.example.attendance.entity.CheckInSession;
import com.example.attendance.service.CheckInService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.*;

/**
 * 二维码签到控制器 — 处理签到会话创建、二维码展示、学生扫码签到
 */
@Controller
@RequestMapping("/checkin")
public class CheckInController {

    @Autowired
    private CheckInService checkInService;

    @Value("${app.courses:算法分析与设计,计算机网络,概率论与数理统计,大学物理,Javaee开发实践}")
    private String coursesConfig;

    /** 服务器基础URL，可从配置文件覆盖，也可由教师在页面上临时指定 */
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    /**
     * 自动检测本机局域网IP列表
     */
    private List<String> detectLanIps() {
        List<String> ips = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (ni.isLoopback() || !ni.isUp()) continue;
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    // 只取 IPv4 且非回环地址
                    if (addr instanceof java.net.Inet4Address && !addr.isLoopbackAddress()) {
                        ips.add(addr.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {}
        return ips;
    }

    /**
     * 1. 教师/管理员：发起签到页面（选择课程，可修改服务器地址）
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @GetMapping("/create")
    public String createCheckInPage(Model model) {
        List<String> courses = Arrays.asList(coursesConfig.split(","));
        List<String> lanIps = detectLanIps();
        model.addAttribute("courses", courses);
        model.addAttribute("baseUrl", baseUrl);
        model.addAttribute("lanIps", lanIps);
        return "checkin-create";
    }

    /**
     * 2. 教师/管理员：创建签到会话，生成二维码
     *    支持教师在页面上临时指定 baseUrl（方便切换 localhost ↔ 局域网IP）
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @PostMapping("/create")
    public String createCheckIn(@RequestParam String courseName,
                                @RequestParam(defaultValue = "") String baseUrlOverride,
                                Model model,
                                HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "unknown";

        // 优先使用教师手动输入的地址，否则用配置文件中的值
        String effectiveBaseUrl = (baseUrlOverride != null && !baseUrlOverride.isEmpty())
                ? baseUrlOverride : baseUrl;

        // 去掉末尾斜杠
        if (effectiveBaseUrl.endsWith("/")) {
            effectiveBaseUrl = effectiveBaseUrl.substring(0, effectiveBaseUrl.length() - 1);
        }

        CheckInService.SessionWithQR result = checkInService.createSession(courseName, username, effectiveBaseUrl);

        model.addAttribute("qrBase64", result.getQrBase64());
        model.addAttribute("session", result.getSession());
        model.addAttribute("scanUrl", effectiveBaseUrl + "/checkin/scan/" + result.getQrToken());
        return "checkin-qrcode";
    }

    /**
     * 3. 学生扫码后访问（公开接口，无需认证）
     *    如果未登录 => 记录token到session，跳转登录页
     *    如果已登录 => 显示签到确认页面
     */
    @GetMapping("/scan/{token}")
    public String scanQR(@PathVariable String token,
                         Model model,
                         HttpServletRequest request) {

        // 验证会话是否有效
        CheckInSession session = checkInService.getActiveSession(token);
        if (session == null) {
            model.addAttribute("error", "签到二维码已过期或无效！请联系老师重新生成。");
            return "checkin-expired";
        }

        // 检查是否已登录
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            // 未登录：将token存入session，跳转登录页
            HttpSession httpSession = request.getSession(true);
            httpSession.setAttribute("CHECKIN_TOKEN", token);
            return "redirect:/login?checkin=true";
        }

        // 已登录：显示签到确认页
        model.addAttribute("session", session);
        model.addAttribute("token", token);
        return "checkin-confirm";
    }

    /**
     * 4. 学生确认签到
     */
    @PostMapping("/scan/{token}")
    public String doCheckIn(@PathVariable String token,
                            HttpServletRequest request,
                            RedirectAttributes redirectAttributes) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            // 未登录：记录token，跳转登录
            HttpSession httpSession = request.getSession(true);
            httpSession.setAttribute("CHECKIN_TOKEN", token);
            return "redirect:/login?checkin=true";
        }

        String username = auth.getName();
        String ip = request.getRemoteAddr();

        CheckInService.CheckInResult result = checkInService.doCheckIn(token, username, ip);

        if (result.isSuccess()) {
            redirectAttributes.addFlashAttribute("successMsg", result.getMessage());
        } else {
            redirectAttributes.addFlashAttribute("errorMsg", result.getMessage());
        }

        return "redirect:/attendance/list";
    }

    /**
     * 5. 教师/管理员：手动关闭签到会话
     */
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @PostMapping("/close/{token}")
    @ResponseBody
    public String closeSession(@PathVariable String token) {
        checkInService.closeSession(token);
        return "签到会话已关闭";
    }
}

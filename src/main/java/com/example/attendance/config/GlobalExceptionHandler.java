package com.example.attendance.config;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 全局异常处理器
 * 捕获文件上传超限等异常，返回友好提示
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 捕获文件大小超过限制的异常（单文件 > 10MB 或总请求 > 50MB）
     * 重定向回上传页面，并携带错误提示
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e,
                                               RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", "上传失败：文件大小超过限制（单文件最大10MB，总请求最大50MB）");
        return "redirect:/attendance/upload";
    }
}

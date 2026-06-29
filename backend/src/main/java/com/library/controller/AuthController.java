package com.library.controller;

import com.library.annotation.AutoLog;
import com.library.common.Result;
import com.library.service.AuthService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @AutoLog(action = "管理员登录", targetType = "admin")
    @PostMapping("/admin/login")
    public Result<Map<String, Object>> adminLogin(
            @RequestParam @NotBlank String username,
            @RequestParam @NotBlank String password) {
        return authService.adminLogin(username, password);
    }

    @AutoLog(action = "学生登录", targetType = "student")
    @PostMapping("/student/login")
    public Result<Map<String, Object>> studentLogin(
            @RequestParam @NotBlank String studentNo,
            @RequestParam @NotBlank String password) {
        return authService.studentLogin(studentNo, password);
    }

    @AutoLog(action = "学生注册", targetType = "student")
    @PostMapping("/student/register")
    public Result<Map<String, Object>> studentRegister(
            @RequestParam @NotBlank String studentNo,
            @RequestParam @NotBlank String name,
            @RequestParam @NotBlank String password,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email) {
        return authService.studentRegister(studentNo, name, password, phone, email);
    }
}

package com.library.controller;

import com.library.common.Result;
import com.library.entity.Student;
import com.library.mapper.StudentMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    @Autowired
    private StudentMapper studentMapper;

    @GetMapping("/profile")
    public Result<Student> profile(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Student s = studentMapper.selectById(userId);
        if (s != null) s.setPassword(null);
        return Result.ok(s);
    }

    @GetMapping("/credit")
    public Result<Map<String, Object>> credit(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Student s = studentMapper.selectById(userId);
        return Result.ok(Map.of("creditScore", s != null ? s.getCreditScore() : 0));
    }
}

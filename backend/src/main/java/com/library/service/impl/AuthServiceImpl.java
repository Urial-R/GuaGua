package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.Admin;
import com.library.entity.Student;
import com.library.mapper.AdminMapper;
import com.library.mapper.StudentMapper;
import com.library.service.AuthService;
import com.library.util.BCryptUtil;
import com.library.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public Result<Map<String, Object>> adminLogin(String username, String password) {
        Admin admin = adminMapper.selectOne(new LambdaQueryWrapper<Admin>()
                .eq(Admin::getUsername, username));
        if (admin == null) {
            throw new BusinessException("用户名或密码错误");
        }
        if (admin.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        if (!BCryptUtil.matches(password, admin.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }

        String token = jwtUtil.generateToken(admin.getId(), admin.getRole());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("id", admin.getId());
        data.put("username", admin.getUsername());
        data.put("name", admin.getName());
        data.put("role", admin.getRole());
        return Result.ok(data);
    }

    @Override
    public Result<Map<String, Object>> studentLogin(String studentNo, String password) {
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, studentNo));
        if (student == null) {
            throw new BusinessException("学号或密码错误");
        }
        if ("banned".equals(student.getStatus())) {
            throw new BusinessException("账号已被封禁");
        }
        if (!BCryptUtil.matches(password, student.getPassword())) {
            throw new BusinessException("学号或密码错误");
        }

        String token = jwtUtil.generateToken(student.getId(), "student");
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("id", student.getId());
        data.put("studentNo", student.getStudentNo());
        data.put("name", student.getName());
        data.put("creditScore", student.getCreditScore());
        return Result.ok(data);
    }

    @Override
    public Result<Map<String, Object>> studentRegister(String studentNo, String name, String password, String phone, String email) {
        Student exist = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, studentNo));
        if (exist != null) {
            throw new BusinessException("该学号已被注册");
        }

        Student student = new Student();
        student.setStudentNo(studentNo);
        student.setName(name);
        student.setPassword(BCryptUtil.encode(password));
        student.setPhone(phone);
        student.setEmail(email);
        student.setStatus("normal");
        student.setMaxReserveCount(3);
        student.setCreditScore(100);
        studentMapper.insert(student);

        String token = jwtUtil.generateToken(student.getId(), "student");
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("id", student.getId());
        data.put("studentNo", student.getStudentNo());
        data.put("name", student.getName());
        data.put("creditScore", student.getCreditScore());
        return Result.ok(data);
    }
}

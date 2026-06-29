package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.annotation.RequireRole;
import com.library.common.Result;
import com.library.entity.Student;
import com.library.entity.Violation;
import com.library.mapper.StudentMapper;
import com.library.mapper.ViolationMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/violations")
public class ViolationController {

    @Autowired
    private ViolationMapper violationMapper;

    @Autowired
    private StudentMapper studentMapper;

    @GetMapping("/my")
    public Result<List<Violation>> my(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.ok(violationMapper.selectList(new LambdaQueryWrapper<Violation>()
                .eq(Violation::getStudentId, userId)
                .orderByDesc(Violation::getCreateTime)));
    }

    @GetMapping("/all")
    @RequireRole({"super", "normal"})
    public Result<List<Violation>> all() {
        List<Violation> list = violationMapper.selectList(new LambdaQueryWrapper<Violation>()
                .orderByDesc(Violation::getCreateTime));
        for (Violation v : list) {
            Student s = studentMapper.selectById(v.getStudentId());
            if (s != null) {
                v.setStudentName(s.getName());
                v.setStudentNo(s.getStudentNo());
            }
        }
        return Result.ok(list);
    }

    @GetMapping("/stats")
    @RequireRole({"super", "normal"})
    public Result<List<Map<String, Object>>> stats() {
        List<Violation> all = violationMapper.selectList(null);
        Map<Long, Integer> counts = new HashMap<>();
        Map<Long, String> names = new HashMap<>();
        for (Violation v : all) {
            counts.merge(v.getStudentId(), 1, Integer::sum);
            if (!names.containsKey(v.getStudentId())) {
                Student s = studentMapper.selectById(v.getStudentId());
                names.put(v.getStudentId(), s != null ? s.getName() : "Unknown");
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        counts.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .forEach(e -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("studentId", e.getKey());
                    item.put("studentName", names.get(e.getKey()));
                    item.put("count", e.getValue());
                    result.add(item);
                });
        return Result.ok(result);
    }
}

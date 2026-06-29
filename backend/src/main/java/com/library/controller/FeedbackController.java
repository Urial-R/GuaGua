package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.Feedback;
import com.library.entity.Student;
import com.library.mapper.FeedbackMapper;
import com.library.mapper.StudentMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackMapper feedbackMapper;

    @Autowired
    private StudentMapper studentMapper;

    @AutoLog(action = "提交反馈", targetType = "feedback")
    @PostMapping
    public Result<?> submit(HttpServletRequest request, @RequestBody Feedback fb) {
        Long studentId = (Long) request.getAttribute("userId");
        fb.setStudentId(studentId);
        fb.setStatus("pending");
        feedbackMapper.insert(fb);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<Feedback>> my(HttpServletRequest request) {
        Long studentId = (Long) request.getAttribute("userId");
        return Result.ok(feedbackMapper.selectList(new LambdaQueryWrapper<Feedback>()
                .eq(Feedback::getStudentId, studentId)
                .orderByDesc(Feedback::getCreateTime)));
    }

    @GetMapping("/all")
    @RequireRole({"super", "normal"})
    public Result<List<Feedback>> all() {
        List<Feedback> list = feedbackMapper.selectList(
                new LambdaQueryWrapper<Feedback>().orderByDesc(Feedback::getCreateTime));
        for (Feedback fb : list) {
            Student s = studentMapper.selectById(fb.getStudentId());
            if (s != null) { fb.setStudentName(s.getName()); fb.setStudentNo(s.getStudentNo()); }
        }
        return Result.ok(list);
    }

    @AutoLog(action = "回复反馈", targetType = "feedback")
    @PutMapping("/{id}/reply")
    @RequireRole({"super", "normal"})
    public Result<?> reply(HttpServletRequest request, @PathVariable Long id, @RequestBody Map<String, String> body) {
        Long adminId = (Long) request.getAttribute("userId");
        Feedback fb = feedbackMapper.selectById(id);
        if (fb == null) throw new BusinessException("反馈不存在");
        fb.setReply(body.get("reply"));
        fb.setAdminId(adminId);
        fb.setReplyTime(LocalDateTime.now());
        fb.setStatus("replied");
        feedbackMapper.updateById(fb);
        return Result.ok();
    }

    @PutMapping("/{id}/archive")
    @RequireRole({"super", "normal"})
    public Result<?> archive(@PathVariable Long id) {
        Feedback fb = feedbackMapper.selectById(id);
        if (fb == null) throw new BusinessException("反馈不存在");
        fb.setStatus("archived");
        feedbackMapper.updateById(fb);
        return Result.ok();
    }
}

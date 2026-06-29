package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.common.Result;
import com.library.entity.Message;
import com.library.mapper.MessageMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    @Autowired
    private MessageMapper messageMapper;

    @GetMapping
    public Result<List<Message>> list(HttpServletRequest request,
            @RequestParam(required = false) String type) {
        Long userId = (Long) request.getAttribute("userId");
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getStudentId, userId)
                .orderByDesc(Message::getCreateTime);
        if (type != null) wrapper.eq(Message::getType, type);
        return Result.ok(messageMapper.selectList(wrapper));
    }

    @PutMapping("/{id}/read")
    public Result<?> read(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        Message msg = messageMapper.selectById(id);
        if (msg == null) return Result.ok();
        if (!msg.getStudentId().equals(userId)) return Result.ok();
        msg.setIsRead(1);
        messageMapper.updateById(msg);
        return Result.ok();
    }

    @PutMapping("/read-all")
    public Result<?> readAll(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        List<Message> unread = messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .eq(Message::getStudentId, userId)
                .eq(Message::getIsRead, 0));
        for (Message m : unread) {
            m.setIsRead(1);
            messageMapper.updateById(m);
        }
        return Result.ok();
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        long count = messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getStudentId, userId)
                .eq(Message::getIsRead, 0));
        return Result.ok(Map.of("count", count));
    }
}

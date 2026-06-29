package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.Announcement;
import com.library.mapper.AnnouncementMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    @Autowired
    private AnnouncementMapper announcementMapper;

    @GetMapping
    public Result<List<Announcement>> published() {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<Announcement>()
                .eq(Announcement::getStatus, "published")
                .and(w -> w.isNull(Announcement::getExpireTime).or().gt(Announcement::getExpireTime, LocalDateTime.now()))
                .orderByDesc(Announcement::getIsPinned)
                .orderByDesc(Announcement::getCreateTime);
        return Result.ok(announcementMapper.selectList(wrapper));
    }

    @GetMapping("/all")
    @RequireRole({"super", "normal"})
    public Result<List<Announcement>> all() {
        return Result.ok(announcementMapper.selectList(
                new LambdaQueryWrapper<Announcement>().orderByDesc(Announcement::getCreateTime)));
    }

    @AutoLog(action = "发布公告", targetType = "announcement")
    @PostMapping
    @RequireRole({"super", "normal"})
    public Result<?> create(HttpServletRequest request, @RequestBody Announcement a) {
        Long adminId = (Long) request.getAttribute("userId");
        a.setAdminId(adminId);
        if (a.getStatus() == null) a.setStatus("published");
        announcementMapper.insert(a);
        return Result.ok();
    }

    @AutoLog(action = "编辑公告", targetType = "announcement")
    @PutMapping("/{id}")
    @RequireRole({"super", "normal"})
    public Result<?> update(@PathVariable Long id, @RequestBody Announcement a) {
        Announcement exist = announcementMapper.selectById(id);
        if (exist == null) throw new BusinessException("公告不存在");
        a.setId(id);
        announcementMapper.updateById(a);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    @RequireRole({"super", "normal"})
    public Result<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) throw new BusinessException("公告不存在");
        a.setStatus((String) body.get("status"));
        if (body.containsKey("isPinned")) a.setIsPinned((Integer) body.get("isPinned"));
        if (body.containsKey("expireTime")) a.setExpireTime(body.get("expireTime") != null
                ? LocalDateTime.parse(body.get("expireTime").toString().replace("T", " ")) : null);
        announcementMapper.updateById(a);
        return Result.ok();
    }

    @AutoLog(action = "删除公告", targetType = "announcement")
    @DeleteMapping("/{id}")
    @RequireRole({"super", "normal"})
    public Result<?> delete(@PathVariable Long id) {
        announcementMapper.deleteById(id);
        return Result.ok();
    }
}

package com.library.controller;

import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.Result;
import com.library.entity.Report;
import com.library.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @AutoLog(action = "提交举报", targetType = "report")
    @PostMapping
    public Result<?> create(HttpServletRequest request,
            @RequestParam Long targetResId,
            @RequestParam String reason,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String idempotencyKey) {
        Long reporterId = (Long) request.getAttribute("userId");
        return reportService.createReport(reporterId, targetResId, reason, description, idempotencyKey);
    }

    @GetMapping("/my")
    public Result<List<Report>> myReports(HttpServletRequest request) {
        Long reporterId = (Long) request.getAttribute("userId");
        return Result.ok(reportService.getMyReports(reporterId));
    }

    @GetMapping("/pending")
    @RequireRole({"super", "normal"})
    public Result<List<Report>> pending() {
        return Result.ok(reportService.getPendingReports());
    }

    @AutoLog(action = "处理举报", targetType = "report")
    @PutMapping("/{id}/handle")
    @RequireRole({"super", "normal"})
    public Result<?> handle(HttpServletRequest request, @PathVariable Long id, @RequestBody Map<String, String> body) {
        Long adminId = (Long) request.getAttribute("userId");
        return reportService.handleReport(id, adminId, body.get("status"), body.get("handleNote"));
    }
}

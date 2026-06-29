package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.Result;
import com.library.entity.Report;

import java.util.List;

public interface ReportService extends IService<Report> {
    Result<?> createReport(Long reporterId, Long targetResId, String reason, String description, String idempotencyKey);
    List<Report> getMyReports(Long reporterId);
    List<Report> getPendingReports();
    Result<?> handleReport(Long reportId, Long adminId, String status, String handleNote);
}

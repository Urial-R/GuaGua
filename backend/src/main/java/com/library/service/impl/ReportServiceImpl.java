package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.*;
import com.library.mapper.*;
import com.library.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements ReportService {

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ViolationMapper violationMapper;

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private SystemConfigMapper systemConfigMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private int getConfigInt(String key, int defaultVal) {
        SystemConfig config = systemConfigMapper.selectOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        if (config != null) {
            try { return Integer.parseInt(config.getConfigValue()); } catch (NumberFormatException e) { return defaultVal; }
        }
        return defaultVal;
    }

    @Override
    @Transactional
    public Result<?> createReport(Long reporterId, Long targetResId, String reason, String description, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
            String lockKey = "idempotent:report:" + idempotencyKey;
            Boolean ok = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 24, TimeUnit.HOURS);
            if (!Boolean.TRUE.equals(ok)) {
                throw new BusinessException("请勿重复提交");
            }
        }

        Reservation targetRes = reservationMapper.selectById(targetResId);
        if (targetRes == null) throw new BusinessException("目标预约不存在");

        // Prevent self-reporting
        if (targetRes.getStudentId().equals(reporterId)) {
            throw new BusinessException("不能举报自己的预约");
        }

        // Prevent duplicate reports (same reporter, same target, pending)
        long duplicateCount = count(new LambdaQueryWrapper<Report>()
                .eq(Report::getReporterId, reporterId)
                .eq(Report::getTargetResId, targetResId)
                .eq(Report::getStatus, "pending"));
        if (duplicateCount > 0) {
            throw new BusinessException("您已举报过该预约，请等待管理员处理");
        }

        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetResId(targetResId);
        report.setReason(reason);
        report.setDescription(description);
        report.setStatus("pending");
        save(report);

        return Result.ok();
    }

    @Override
    public List<Report> getMyReports(Long reporterId) {
        return list(new LambdaQueryWrapper<Report>()
                .eq(Report::getReporterId, reporterId)
                .orderByDesc(Report::getCreateTime));
    }

    @Override
    public List<Report> getPendingReports() {
        List<Report> reports = list(new LambdaQueryWrapper<Report>()
                .eq(Report::getStatus, "pending")
                .orderByAsc(Report::getCreateTime));
        for (Report r : reports) {
            Student s = studentMapper.selectById(r.getReporterId());
            if (s != null) r.setReporterName(s.getName());
        }
        return reports;
    }

    @Override
    @Transactional
    public Result<?> handleReport(Long reportId, Long adminId, String status, String handleNote) {
        Report report = getById(reportId);
        if (report == null) throw new BusinessException("举报不存在");
        if (!"pending".equals(report.getStatus())) throw new BusinessException("举报已处理");

        report.setStatus(status);
        report.setAdminId(adminId);
        report.setHandleTime(LocalDateTime.now());
        report.setHandleNote(handleNote);
        updateById(report);

        if ("approved".equals(status)) {
            Reservation targetRes = reservationMapper.selectById(report.getTargetResId());
            if (targetRes != null) {
                int reportPoints = getConfigInt("report_points", 10);

                Violation v = new Violation();
                v.setStudentId(targetRes.getStudentId());
                v.setReservationId(report.getTargetResId());
                v.setReason("被举报核实：" + report.getReason());
                v.setDeductionPoints(reportPoints);
                v.setAdminId(adminId);
                violationMapper.insert(v);

                Student student = studentMapper.selectById(targetRes.getStudentId());
                if (student != null) {
                    student.setCreditScore(Math.max(0, student.getCreditScore() - reportPoints));
                    studentMapper.updateById(student);
                }

                Message msg = new Message();
                msg.setStudentId(targetRes.getStudentId());
                msg.setTitle("违规通知");
                msg.setContent("您的预约因被举报（" + report.getReason() + "）核实属实，扣除" + reportPoints + "分信用分。");
                msg.setType("report");
                msg.setIsRead(0);
                messageMapper.insert(msg);
            }
        }

        return Result.ok();
    }
}

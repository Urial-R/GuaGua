package com.library.controller;

import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.Result;
import com.library.entity.Reservation;
import com.library.service.ReservationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @AutoLog(action = "创建预约", targetType = "reservation")
    @PostMapping
    public Result<Map<String, Object>> create(
            HttpServletRequest request,
            @RequestParam Long seatId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(required = false) String idempotencyKey,
            @RequestParam(required = false) List<Long> memberIds) {
        Long studentId = (Long) request.getAttribute("userId");
        return reservationService.createReservation(studentId, seatId, startTime, endTime, idempotencyKey, memberIds);
    }

    @AutoLog(action = "签到", targetType = "reservation")
    @PutMapping("/{id}/checkin")
    public Result<?> checkin(HttpServletRequest request, @PathVariable Long id) {
        Long studentId = (Long) request.getAttribute("userId");
        return reservationService.checkin(id, studentId);
    }

    @AutoLog(action = "取消预约", targetType = "reservation")
    @PutMapping("/{id}/cancel")
    public Result<?> cancel(HttpServletRequest request, @PathVariable Long id) {
        Long studentId = (Long) request.getAttribute("userId");
        return reservationService.cancel(id, studentId);
    }

    @AutoLog(action = "续座", targetType = "reservation")
    @PutMapping("/{id}/extend")
    public Result<?> extend(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestParam int extendMinutes,
            @RequestParam(required = false) String idempotencyKey) {
        Long studentId = (Long) request.getAttribute("userId");
        return reservationService.extend(id, studentId, extendMinutes, idempotencyKey);
    }

    @AutoLog(action = "确认参与研讨室", targetType = "reservation_member")
    @PutMapping("/members/{memberId}/confirm")
    public Result<?> confirmMember(HttpServletRequest request, @PathVariable Long memberId) {
        Long studentId = (Long) request.getAttribute("userId");
        return reservationService.confirmMember(memberId, studentId);
    }

    @GetMapping("/my")
    public Result<List<Reservation>> myReservations(HttpServletRequest request) {
        Long studentId = (Long) request.getAttribute("userId");
        return Result.ok(reservationService.getMyReservations(studentId));
    }

    @GetMapping("/all")
    @RequireRole({"super", "normal"})
    public Result<List<Reservation>> all(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long seatId,
            @RequestParam(required = false) Long studentId) {
        return Result.ok(reservationService.getAllReservations(page, size, status, seatId, studentId));
    }
}

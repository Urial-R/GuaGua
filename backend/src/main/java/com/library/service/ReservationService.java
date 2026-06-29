package com.library.service;

import com.library.common.Result;
import com.library.entity.Reservation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface ReservationService {
    Result<Map<String, Object>> createReservation(Long studentId, Long seatId, LocalDateTime startTime, LocalDateTime endTime, String idempotencyKey, List<Long> memberIds);
    Result<?> checkin(Long reservationId, Long studentId);
    Result<?> cancel(Long reservationId, Long studentId);
    Result<?> extend(Long reservationId, Long studentId, int extendMinutes, String idempotencyKey);
    List<Reservation> getMyReservations(Long studentId);
    List<Reservation> getAllReservations(Integer page, Integer size, String status, Long seatId, Long studentId);

    /** Confirm membership in a study room reservation */
    Result<?> confirmMember(Long memberId, Long studentId);
}

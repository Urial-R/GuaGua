package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.Reservation;
import com.library.entity.Seat;
import com.library.entity.SeatExchange;
import com.library.entity.Student;
import com.library.mapper.ReservationMapper;
import com.library.mapper.SeatExchangeMapper;
import com.library.mapper.SeatMapper;
import com.library.mapper.StudentMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/exchanges")
public class ExchangeController {

    @Autowired
    private SeatExchangeMapper seatExchangeMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @AutoLog(action = "提交换座申请", targetType = "seat_exchange")
    @PostMapping
    public Result<?> create(HttpServletRequest request,
            @RequestParam Long fromReservationId,
            @RequestParam Long toSeatId,
            @RequestParam String reason,
            @RequestParam(required = false) String idempotencyKey) {
        Long studentId = (Long) request.getAttribute("userId");

        if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
            String lockKey = "idempotent:exchange:" + idempotencyKey;
            Boolean ok = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 24, TimeUnit.HOURS);
            if (!Boolean.TRUE.equals(ok)) throw new BusinessException("请勿重复提交");
        }

        Reservation fromRes = reservationMapper.selectById(fromReservationId);
        if (fromRes == null || !fromRes.getStudentId().equals(studentId)) throw new BusinessException("原预约不存在");
        if (!"checked_in".equals(fromRes.getStatus())) throw new BusinessException("只有已签到的预约才能申请换座");

        Seat toSeat = seatMapper.selectById(toSeatId);
        if (toSeat == null || !"active".equals(toSeat.getStatus())) throw new BusinessException("目标座位不可用");

        SeatExchange exchange = new SeatExchange();
        exchange.setFromReservationId(fromReservationId);
        exchange.setToSeatId(toSeatId);
        exchange.setStudentId(studentId);
        exchange.setReason(reason);
        exchange.setStatus("pending");
        exchange.setIdempotencyKey(idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString());
        seatExchangeMapper.insert(exchange);

        return Result.ok();
    }

    @GetMapping("/pending")
    @RequireRole({"super", "normal"})
    public Result<List<SeatExchange>> pending() {
        List<SeatExchange> list = seatExchangeMapper.selectList(new LambdaQueryWrapper<SeatExchange>()
                .eq(SeatExchange::getStatus, "pending")
                .orderByAsc(SeatExchange::getCreateTime));
        for (SeatExchange e : list) {
            Student s = studentMapper.selectById(e.getStudentId());
            if (s != null) e.setStudentName(s.getName());
            Reservation from = reservationMapper.selectById(e.getFromReservationId());
            if (from != null) {
                Seat fs = seatMapper.selectById(from.getSeatId());
                if (fs != null) e.setFromSeatNumber(fs.getSeatNumber());
            }
            Seat ts = seatMapper.selectById(e.getToSeatId());
            if (ts != null) e.setToSeatNumber(ts.getSeatNumber());
        }
        return Result.ok(list);
    }

    @AutoLog(action = "处理换座申请", targetType = "seat_exchange")
    @PutMapping("/{id}/handle")
    @RequireRole({"super", "normal"})
    public Result<?> handle(HttpServletRequest request, @PathVariable Long id, @RequestBody Map<String, String> body) {
        Long adminId = (Long) request.getAttribute("userId");
        SeatExchange exchange = seatExchangeMapper.selectById(id);
        if (exchange == null || !"pending".equals(exchange.getStatus())) throw new BusinessException("申请不存在或已处理");

        String status = body.get("status");
        exchange.setStatus(status);
        exchange.setAdminId(adminId);
        exchange.setHandleTime(LocalDateTime.now());
        exchange.setHandleNote(body.get("handleNote"));
        seatExchangeMapper.updateById(exchange);

        if ("approved".equals(status)) {
            // Validate original reservation is still checked_in
            Reservation fromRes = reservationMapper.selectById(exchange.getFromReservationId());
            if (fromRes == null || !"checked_in".equals(fromRes.getStatus())) {
                exchange.setStatus("rejected");
                exchange.setHandleNote("(系统驳回)原预约状态已变更");
                seatExchangeMapper.updateById(exchange);
                throw new BusinessException("原预约状态已变更，审核自动驳回");
            }

            // Validate target seat is still usable
            Seat toSeat = seatMapper.selectById(exchange.getToSeatId());
            if (toSeat == null || !"active".equals(toSeat.getStatus())) {
                exchange.setStatus("rejected");
                exchange.setHandleNote("(系统驳回)目标座位已不可用");
                seatExchangeMapper.updateById(exchange);
                throw new BusinessException("目标座位已不可用，审核自动驳回");
            }

            // Validate no time conflict on target seat
            List<Reservation> conflicts = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getSeatId, exchange.getToSeatId())
                    .in(Reservation::getStatus, "pending", "checked_in")
                    .lt(Reservation::getStartTime, fromRes.getEndTime())
                    .gt(Reservation::getEndTime, fromRes.getStartTime())
                    .ne(Reservation::getId, fromRes.getId()));
            if (!conflicts.isEmpty()) {
                exchange.setStatus("rejected");
                exchange.setHandleNote("(系统驳回)目标座位在该时段已被占用");
                seatExchangeMapper.updateById(exchange);
                throw new BusinessException("目标座位在该时段已被占用，审核自动驳回");
            }

            fromRes.setSeatId(exchange.getToSeatId());
            reservationMapper.updateById(fromRes);
        }

        return Result.ok();
    }
}

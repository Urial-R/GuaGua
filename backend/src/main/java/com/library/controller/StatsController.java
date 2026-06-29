package com.library.controller;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.annotation.RequireRole;
import com.library.common.Result;
import com.library.entity.Reservation;
import com.library.entity.Seat;
import com.library.entity.Violation;
import com.library.entity.Zone;
import com.library.mapper.ReservationMapper;
import com.library.mapper.SeatMapper;
import com.library.mapper.ViolationMapper;
import com.library.mapper.ZoneMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stats")
@RequireRole({"super", "normal"})
public class StatsController {

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private ZoneMapper zoneMapper;

    @Autowired
    private ViolationMapper violationMapper;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        long totalSeats = seatMapper.selectCount(null);
        long activeSeats = seatMapper.selectCount(new LambdaQueryWrapper<Seat>().eq(Seat::getStatus, "active"));
        long todayReservations = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .ge(Reservation::getCreateTime, LocalDate.now().atStartOfDay()));
        long currentOccupied = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, "checked_in"));
        long todayViolations = violationMapper.selectCount(new LambdaQueryWrapper<Violation>()
                .ge(Violation::getCreateTime, LocalDate.now().atStartOfDay()));

        data.put("totalSeats", totalSeats);
        data.put("activeSeats", activeSeats);
        data.put("todayReservations", todayReservations);
        data.put("currentOccupied", currentOccupied);
        data.put("occupancyRate", totalSeats > 0 ? Math.round(currentOccupied * 100.0 / activeSeats) : 0);
        data.put("todayViolations", todayViolations);
        return Result.ok(data);
    }

    @GetMapping("/hourly-occupancy")
    public Result<List<Map<String, Object>>> hourlyOccupancy() {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        List<Reservation> todayRes = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .ge(Reservation::getStartTime, todayStart)
                .le(Reservation::getEndTime, todayEnd)
                .in(Reservation::getStatus, "pending", "checked_in", "completed"));

        long totalActive = seatMapper.selectCount(new LambdaQueryWrapper<Seat>().eq(Seat::getStatus, "active"));
        List<Map<String, Object>> result = new ArrayList<>();

        for (int h = 8; h <= 22; h++) {
            int hour = h;
            LocalDateTime slotStart = LocalDateTime.of(LocalDate.now(), LocalTime.of(hour, 0));
            LocalDateTime slotEnd = slotStart.plusHours(1);
            long count = todayRes.stream()
                    .filter(r -> r.getStartTime().isBefore(slotEnd) && r.getEndTime().isAfter(slotStart))
                    .count();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("hour", String.format("%02d:00", hour));
            item.put("count", count);
            item.put("rate", totalActive > 0 ? Math.round(count * 100.0 / totalActive) : 0);
            result.add(item);
        }
        return Result.ok(result);
    }

    @GetMapping("/daily-trend")
    public Result<List<Map<String, Object>>> dailyTrend(@RequestParam(defaultValue = "7") int days) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            long count = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                    .ge(Reservation::getCreateTime, date.atStartOfDay())
                    .lt(Reservation::getCreateTime, date.plusDays(1).atStartOfDay()));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date.format(DateTimeFormatter.ISO_LOCAL_DATE));
            item.put("count", count);
            result.add(item);
        }
        return Result.ok(result);
    }

    @GetMapping("/zone-ranking")
    public Result<List<Map<String, Object>>> zoneRanking() {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        List<Reservation> todayRes = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .ge(Reservation::getCreateTime, todayStart)
                .le(Reservation::getCreateTime, todayEnd));

        Set<Long> seatIds = todayRes.stream().map(Reservation::getSeatId).collect(Collectors.toSet());
        Map<Long, Seat> seatMap = seatMapper.selectBatchIds(seatIds).stream()
                .collect(Collectors.toMap(Seat::getId, s -> s));
        Map<Long, Zone> zoneMap = zoneMapper.selectList(null).stream()
                .collect(Collectors.toMap(Zone::getId, z -> z));

        Map<Long, Long> zoneCount = new HashMap<>();
        for (Reservation r : todayRes) {
            Seat s = seatMap.get(r.getSeatId());
            if (s != null) zoneCount.merge(s.getZoneId(), 1L, Long::sum);
        }

        return Result.ok(zoneCount.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("zoneId", e.getKey());
                    Zone z = zoneMap.get(e.getKey());
                    item.put("zoneName", z != null ? z.getName() : "Unknown");
                    item.put("count", e.getValue());
                    return item;
                }).collect(Collectors.toList()));
    }

    @GetMapping("/export/reservations")
    public void exportReservations(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("预约数据", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .orderByDesc(Reservation::getCreateTime));
        List<List<String>> data = new ArrayList<>();
        data.add(Arrays.asList("ID", "座位ID", "学生ID", "开始时间", "结束时间", "状态", "签到时间", "创建时间"));
        for (Reservation r : list) {
            data.add(Arrays.asList(
                    String.valueOf(r.getId()), String.valueOf(r.getSeatId()), String.valueOf(r.getStudentId()),
                    r.getStartTime() != null ? r.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "",
                    r.getEndTime() != null ? r.getEndTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "",
                    r.getStatus(),
                    r.getSignInTime() != null ? r.getSignInTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "",
                    r.getCreateTime() != null ? r.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : ""
            ));
        }
        EasyExcel.write(response.getOutputStream()).sheet("预约数据").doWrite(data);
    }

    @GetMapping("/export/violations")
    public void exportViolations(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("违规数据", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        List<Violation> list = violationMapper.selectList(null);
        List<List<String>> data = new ArrayList<>();
        data.add(Arrays.asList("ID", "学生ID", "预约ID", "原因", "扣分", "创建时间"));
        for (Violation v : list) {
            data.add(Arrays.asList(
                    String.valueOf(v.getId()), String.valueOf(v.getStudentId()),
                    v.getReservationId() != null ? String.valueOf(v.getReservationId()) : "",
                    v.getReason(), String.valueOf(v.getDeductionPoints()),
                    v.getCreateTime() != null ? v.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : ""
            ));
        }
        EasyExcel.write(response.getOutputStream()).sheet("违规数据").doWrite(data);
    }

    @GetMapping("/export/occupancy")
    public void exportOccupancy(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("使用率数据", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        // Reuse hourly data
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        List<Reservation> todayRes = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .ge(Reservation::getStartTime, todayStart)
                .le(Reservation::getEndTime, todayEnd)
                .in(Reservation::getStatus, "pending", "checked_in", "completed"));
        long totalActive = seatMapper.selectCount(new LambdaQueryWrapper<Seat>().eq(Seat::getStatus, "active"));
        List<List<String>> data = new ArrayList<>();
        data.add(Arrays.asList("时段", "占用数", "占用率(%)"));
        for (int h = 8; h <= 22; h++) {
            LocalDateTime slotStart = LocalDateTime.of(LocalDate.now(), LocalTime.of(h, 0));
            LocalDateTime slotEnd = slotStart.plusHours(1);
            long count = todayRes.stream()
                    .filter(r -> r.getStartTime().isBefore(slotEnd) && r.getEndTime().isAfter(slotStart))
                    .count();
            data.add(Arrays.asList(String.format("%02d:00", h), String.valueOf(count),
                    String.valueOf(totalActive > 0 ? Math.round(count * 100.0 / totalActive) : 0)));
        }
        EasyExcel.write(response.getOutputStream()).sheet("使用率").doWrite(data);
    }
}

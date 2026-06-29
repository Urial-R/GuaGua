package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.BusinessException;
import com.library.entity.Reservation;
import com.library.entity.Seat;
import com.library.entity.Zone;
import com.library.mapper.ReservationMapper;
import com.library.mapper.SeatMapper;
import com.library.mapper.ZoneMapper;
import com.library.service.SeatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SeatServiceImpl extends ServiceImpl<SeatMapper, Seat> implements SeatService {

    @Autowired
    private ZoneMapper zoneMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Override
    public List<Seat> getByZone(Long zoneId) {
        return list(new LambdaQueryWrapper<Seat>()
                .eq(Seat::getZoneId, zoneId)
                .orderByAsc(Seat::getRowNum, Seat::getColNum));
    }

    @Override
    public List<Map<String, Object>> getSeatMap(Integer floor, Integer hasPower, Integer hasLamp, Integer isWindow) {
        LambdaQueryWrapper<Zone> zoneWrapper = new LambdaQueryWrapper<Zone>()
                .eq(Zone::getStatus, 1);
        if (floor != null) {
            zoneWrapper.eq(Zone::getFloor, floor);
        }
        List<Zone> zones = zoneMapper.selectList(zoneWrapper);
        if (zones.isEmpty()) return Collections.emptyList();
        List<Long> zoneIds = zones.stream().map(Zone::getId).collect(Collectors.toList());

        LambdaQueryWrapper<Seat> seatWrapper = new LambdaQueryWrapper<Seat>()
                .in(Seat::getZoneId, zoneIds);
        if (hasPower != null) seatWrapper.eq(Seat::getHasPower, hasPower);
        if (hasLamp != null) seatWrapper.eq(Seat::getHasLamp, hasLamp);
        if (isWindow != null) seatWrapper.eq(Seat::getIsWindow, isWindow);
        List<Seat> seats = list(seatWrapper);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        List<Reservation> activeReservations = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .in(Reservation::getSeatId, seats.stream().map(Seat::getId).collect(Collectors.toList()))
                .in(Reservation::getStatus, "pending", "checked_in")
                .ge(Reservation::getStartTime, todayStart)
                .le(Reservation::getEndTime, todayEnd));

        Set<Long> reservedSeatIds = activeReservations.stream()
                .filter(r -> r.getStartTime().isBefore(now.plusMinutes(30)) && r.getEndTime().isAfter(now))
                .map(Reservation::getSeatId)
                .collect(Collectors.toSet());

        Map<Long, List<Map<String, Object>>> zoneMap = new LinkedHashMap<>();
        Map<Long, Zone> zoneCache = zones.stream().collect(Collectors.toMap(Zone::getId, z -> z));

        for (Seat seat : seats) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", seat.getId());
            item.put("seatNumber", seat.getSeatNumber());
            item.put("rowNum", seat.getRowNum());
            item.put("colNum", seat.getColNum());
            item.put("hasPower", seat.getHasPower());
            item.put("hasLamp", seat.getHasLamp());
            item.put("isWindow", seat.getIsWindow());
            item.put("seatType", seat.getSeatType());
            item.put("status", seat.getStatus());
            if ("maint".equals(seat.getStatus())) {
                item.put("reserveStatus", "maint");
            } else if ("disabled".equals(seat.getStatus())) {
                item.put("reserveStatus", "disabled");
            } else if (reservedSeatIds.contains(seat.getId())) {
                item.put("reserveStatus", "reserved");
            } else {
                item.put("reserveStatus", "free");
            }
            zoneMap.computeIfAbsent(seat.getZoneId(), k -> new ArrayList<>()).add(item);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, List<Map<String, Object>>> entry : zoneMap.entrySet()) {
            Map<String, Object> zoneEntry = new LinkedHashMap<>();
            Zone z = zoneCache.get(entry.getKey());
            zoneEntry.put("zoneId", entry.getKey());
            zoneEntry.put("zoneName", z != null ? z.getName() : "");
            zoneEntry.put("floor", z != null ? z.getFloor() : null);
            zoneEntry.put("type", z != null ? z.getType() : "");
            zoneEntry.put("minPeople", z != null ? z.getMinPeople() : 1);
            zoneEntry.put("seats", entry.getValue());
            result.add(zoneEntry);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getTimeline(Long seatId, String date) {
        Seat seat = getById(seatId);
        if (seat == null) throw new BusinessException("座位不存在");

        LocalDate queryDate = date != null ? LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE) : LocalDate.now();
        LocalDateTime dayStart = LocalDateTime.of(queryDate, LocalTime.MIN);
        LocalDateTime dayEnd = LocalDateTime.of(queryDate, LocalTime.MAX);

        List<Reservation> reservations = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getSeatId, seatId)
                .ge(Reservation::getStartTime, dayStart)
                .le(Reservation::getEndTime, dayEnd)
                .in(Reservation::getStatus, "pending", "checked_in", "completed")
                .orderByAsc(Reservation::getStartTime));

        return reservations.stream().map(r -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("startTime", r.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")));
            item.put("endTime", r.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm")));
            item.put("status", r.getStatus());
            return item;
        }).collect(Collectors.toList());
    }

    @Override
    public void updateStatus(Long id, String status) {
        Seat seat = getById(id);
        if (seat == null) throw new BusinessException("座位不存在");
        seat.setStatus(status);
        updateById(seat);
    }

    @Override
    public void batchUpdateStatus(List<Long> ids, String status) {
        List<Seat> seats = listByIds(ids);
        seats.forEach(s -> s.setStatus(status));
        updateBatchById(seats);
    }

    @Override
    public String getQrCode(Long seatId) {
        Seat seat = getById(seatId);
        if (seat == null) throw new BusinessException("座位不存在");
        return String.valueOf(seatId);
    }
}

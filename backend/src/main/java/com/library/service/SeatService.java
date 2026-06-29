package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.entity.Seat;

import java.util.List;
import java.util.Map;

public interface SeatService extends IService<Seat> {
    List<Seat> getByZone(Long zoneId);
    List<Map<String, Object>> getSeatMap(Integer floor, Integer hasPower, Integer hasLamp, Integer isWindow);
    List<Map<String, Object>> getTimeline(Long seatId, String date);
    void updateStatus(Long id, String status);
    void batchUpdateStatus(List<Long> ids, String status);
    String getQrCode(Long seatId);
}

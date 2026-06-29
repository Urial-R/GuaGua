package com.library.controller;

import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.Result;
import com.library.entity.Seat;
import com.library.service.SeatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seats")
public class SeatController {

    @Autowired
    private SeatService seatService;

    @GetMapping("/zone/{zoneId}")
    public Result<List<Seat>> getByZone(@PathVariable Long zoneId) {
        return Result.ok(seatService.getByZone(zoneId));
    }

    @GetMapping("/{id}")
    public Result<Seat> getById(@PathVariable Long id) {
        return Result.ok(seatService.getById(id));
    }

    @GetMapping("/map")
    public Result<List<Map<String, Object>>> getMap(
            @RequestParam(required = false) Integer floor,
            @RequestParam(required = false) Integer hasPower,
            @RequestParam(required = false) Integer hasLamp,
            @RequestParam(required = false) Integer isWindow) {
        return Result.ok(seatService.getSeatMap(floor, hasPower, hasLamp, isWindow));
    }

    @GetMapping("/timeline/{id}")
    public Result<List<Map<String, Object>>> getTimeline(
            @PathVariable Long id,
            @RequestParam(required = false) String date) {
        return Result.ok(seatService.getTimeline(id, date));
    }

    @AutoLog(action = "更新座位", targetType = "seat")
    @PutMapping("/{id}")
    @RequireRole({"super", "normal"})
    public Result<?> update(@PathVariable Long id, @RequestBody Seat seat) {
        seat.setId(id);
        seatService.updateById(seat);
        return Result.ok();
    }

    @AutoLog(action = "更新座位状态", targetType = "seat")
    @PutMapping("/{id}/status")
    @RequireRole({"super", "normal"})
    public Result<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        seatService.updateStatus(id, body.get("status"));
        return Result.ok();
    }

    @AutoLog(action = "批量更新座位状态", targetType = "seat")
    @PostMapping("/batch-status")
    @RequireRole({"super", "normal"})
    public Result<?> batchUpdateStatus(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Long> ids = ((List<Integer>) body.get("ids")).stream().map(Long::valueOf).toList();
        seatService.batchUpdateStatus(ids, (String) body.get("status"));
        return Result.ok();
    }

    @GetMapping("/qrcode/{id}")
    @RequireRole({"super", "normal"})
    public Result<String> getQrCode(@PathVariable Long id) {
        return Result.ok(seatService.getQrCode(id));
    }
}

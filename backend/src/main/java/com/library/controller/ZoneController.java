package com.library.controller;

import com.library.annotation.AutoLog;
import com.library.annotation.RequireRole;
import com.library.common.Result;
import com.library.entity.Zone;
import com.library.service.ZoneService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/zones")
public class ZoneController {

    @Autowired
    private ZoneService zoneService;

    @GetMapping
    public Result<List<Zone>> list(@RequestParam(required = false) Integer floor) {
        return Result.ok(zoneService.getByFloor(floor));
    }

    @AutoLog(action = "创建区域", targetType = "zone")
    @PostMapping
    @RequireRole({"super", "normal"})
    public Result<Zone> create(@Valid @RequestBody Zone zone) {
        zoneService.save(zone);
        return Result.ok(zone);
    }

    @AutoLog(action = "更新区域", targetType = "zone")
    @PutMapping("/{id}")
    @RequireRole({"super", "normal"})
    public Result<Zone> update(@PathVariable Long id, @Valid @RequestBody Zone zone) {
        zone.setId(id);
        zoneService.updateById(zone);
        return Result.ok(zone);
    }

    @AutoLog(action = "删除区域", targetType = "zone")
    @DeleteMapping("/{id}")
    @RequireRole({"super", "normal"})
    public Result<?> delete(@PathVariable Long id) {
        zoneService.removeById(id);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    @RequireRole({"super", "normal"})
    public Result<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        zoneService.updateStatus(id, body.get("status"));
        return Result.ok();
    }
}

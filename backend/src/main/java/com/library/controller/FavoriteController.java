package com.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.common.BusinessException;
import com.library.common.Result;
import com.library.entity.Favorite;
import com.library.entity.Seat;
import com.library.entity.Zone;
import com.library.mapper.FavoriteMapper;
import com.library.mapper.SeatMapper;
import com.library.mapper.ZoneMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private ZoneMapper zoneMapper;

    @PostMapping
    public Result<?> add(HttpServletRequest request, @RequestParam Long seatId) {
        Long userId = (Long) request.getAttribute("userId");
        Long count = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getStudentId, userId)
                .eq(Favorite::getSeatId, seatId));
        if (count > 0) throw new BusinessException("已收藏该座位");

        Favorite f = new Favorite();
        f.setStudentId(userId);
        f.setSeatId(seatId);
        favoriteMapper.insert(f);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<?> remove(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        Favorite favorite = favoriteMapper.selectById(id);
        if (favorite == null) return Result.ok();
        if (!favorite.getStudentId().equals(userId)) throw new BusinessException("只能删除自己的收藏");
        favoriteMapper.deleteById(id);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<Favorite>> my(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getStudentId, userId)
                .orderByDesc(Favorite::getCreateTime));

        Set<Long> seatIds = favorites.stream().map(Favorite::getSeatId).collect(Collectors.toSet());
        if (!seatIds.isEmpty()) {
            Map<Long, Seat> seatMap = seatMapper.selectBatchIds(seatIds).stream()
                    .collect(Collectors.toMap(Seat::getId, s -> s));
            for (Favorite f : favorites) {
                Seat s = seatMap.get(f.getSeatId());
                if (s != null) {
                    f.setSeatNumber(s.getSeatNumber());
                    f.setHasPower(s.getHasPower());
                    f.setHasLamp(s.getHasLamp());
                    f.setIsWindow(s.getIsWindow());
                    Zone z = zoneMapper.selectById(s.getZoneId());
                    if (z != null) {
                        f.setZoneName(z.getName());
                        f.setFloor(z.getFloor());
                    }
                }
            }
        }
        return Result.ok(favorites);
    }
}

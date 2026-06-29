package com.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.BusinessException;
import com.library.entity.Zone;
import com.library.mapper.ZoneMapper;
import com.library.service.ZoneService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ZoneServiceImpl extends ServiceImpl<ZoneMapper, Zone> implements ZoneService {

    @Override
    public List<Zone> getByFloor(Integer floor) {
        LambdaQueryWrapper<Zone> wrapper = new LambdaQueryWrapper<>();
        if (floor != null) {
            wrapper.eq(Zone::getFloor, floor);
        }
        wrapper.orderByAsc(Zone::getFloor, Zone::getId);
        return list(wrapper);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Zone zone = getById(id);
        if (zone == null) {
            throw new BusinessException("区域不存在");
        }
        zone.setStatus(status);
        updateById(zone);
    }
}

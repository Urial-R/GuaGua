package com.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.library.entity.Zone;

import java.util.List;

public interface ZoneService extends IService<Zone> {
    List<Zone> getByFloor(Integer floor);
    void updateStatus(Long id, Integer status);
}

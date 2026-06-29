package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("favorite")
public class Favorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long seatId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String seatNumber;
    @TableField(exist = false)
    private String zoneName;
    @TableField(exist = false)
    private Integer floor;
    @TableField(exist = false)
    private Integer hasPower;
    @TableField(exist = false)
    private Integer hasLamp;
    @TableField(exist = false)
    private Integer isWindow;
}

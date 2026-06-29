package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("seat")
public class Seat {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long zoneId;
    private String seatNumber;
    private Integer rowNum;
    private Integer colNum;
    private Integer hasPower;
    private Integer hasLamp;
    private Integer isWindow;
    private String seatType;
    private String status;
    private String qrCode;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;

    // transient fields for seat map
    @TableField(exist = false)
    private String currentReservationStatus;
}

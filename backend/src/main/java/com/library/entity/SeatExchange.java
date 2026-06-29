package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("seat_exchange")
public class SeatExchange {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fromReservationId;
    private Long toSeatId;
    private Long studentId;
    private String reason;
    private String status;
    private Long adminId;
    private LocalDateTime handleTime;
    private String handleNote;
    private String idempotencyKey;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String studentName;
    @TableField(exist = false)
    private String fromSeatNumber;
    @TableField(exist = false)
    private String toSeatNumber;
}

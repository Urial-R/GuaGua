package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reservation")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long seatId;
    private Long studentId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private LocalDateTime signInTime;
    private String autoCancelReason;
    private Integer ruleLock;
    private String idempotencyKey;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;

    @TableField(exist = false)
    private String seatNumber;
    @TableField(exist = false)
    private String zoneName;
    @TableField(exist = false)
    private Integer floor;
    @TableField(exist = false)
    private String studentName;
    @TableField(exist = false)
    private String studentNo;
}

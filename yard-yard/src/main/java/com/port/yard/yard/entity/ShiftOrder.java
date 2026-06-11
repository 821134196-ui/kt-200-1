package com.port.yard.yard.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_shift_order")
public class ShiftOrder extends BaseEntity {

    private String orderNo;

    private String shiftType;

    private String containerNo;

    private String containerType;

    private String loadStatus;

    private String fromSlot;

    private String toSlot;

    private Integer overCount;

    private String overContainerNos;

    private String status;

    private String priority;

    private String reason;

    private String equipmentNo;

    private String operator;

    private LocalDateTime planTime;

    private LocalDateTime startTime;

    private LocalDateTime finishTime;

    private String remark;
}

package com.port.yard.equipment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_equipment_task")
public class EquipmentTask extends BaseEntity {

    private String taskNo;

    private String taskType;

    private Integer priority;

    private String sourceModule;

    private String refOrderNo;

    private String containerNo;

    private String containerType;

    private String fromSlot;

    private String toSlot;

    private String fromZone;

    private String toZone;

    private String assignedEquipment;

    private String preferredEquipmentType;

    private String status;

    private LocalDateTime planTime;

    private LocalDateTime assignTime;

    private LocalDateTime startTime;

    private LocalDateTime finishTime;

    private String operator;

    private Integer estimatedMinutes;

    private Integer actualMinutes;

    private String failReason;

    private String remark;
}

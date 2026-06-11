package com.port.yard.equipment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_equipment")
public class Equipment extends BaseEntity {

    private String equipmentNo;

    private String equipmentName;

    private String equipmentType;

    private String manufacturer;

    private String model;

    private Integer yearBuilt;

    private BigDecimal liftingCapacity;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private String currentZone;

    private String status;

    private String operator;

    private LocalDateTime lastMaintenanceTime;

    private LocalDateTime nextMaintenanceTime;

    private Integer totalWorkingHours;

    private String remark;
}

package com.port.yard.vessel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_vessel_plan")
public class VesselPlan extends BaseEntity {

    private String planNo;

    private String planType;

    private String vesselCode;

    private String vesselName;

    private String inboundVoyage;

    private String outboundVoyage;

    private String direction;

    private String batchNo;

    private LocalDateTime planStart;

    private LocalDateTime planEnd;

    private Integer planCount;

    private Integer actualCount;

    private String status;

    private String operator;

    private String remark;
}

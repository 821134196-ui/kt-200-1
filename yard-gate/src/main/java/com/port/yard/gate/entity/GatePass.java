package com.port.yard.gate.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import com.port.yard.common.enums.GateDirectionEnum;
import com.port.yard.common.enums.GatePassStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_gate_pass")
public class GatePass extends BaseEntity {

    private String passNo;

    private String direction;

    private String gateNo;

    private String laneNo;

    private String containerNo;

    private String containerType;

    private String loadStatus;

    private String truckPlate;

    private String driverName;

    private String driverPhone;

    private String idempotentKey;

    private String appointmentNo;

    private String eirNo;

    private String status;

    private String ocrContainerNo;

    private String ocrTruckPlate;

    private String sealNo;

    private BigDecimal grossWeight;

    private BigDecimal tareWeight;

    private BigDecimal cargoWeight;

    private String weighbridgeNo;

    private Boolean inspectRequired;

    private String inspectResult;

    private String inspectRemark;

    private String rejectReason;

    private LocalDateTime arrivalTime;

    private LocalDateTime ocrTime;

    private LocalDateTime weighTime;

    private LocalDateTime inspectTime;

    private LocalDateTime approvedTime;

    private LocalDateTime passTime;

    private String operator;

    private String remark;
}

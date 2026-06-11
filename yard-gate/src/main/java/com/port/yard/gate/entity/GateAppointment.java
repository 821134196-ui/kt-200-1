package com.port.yard.gate.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_gate_appointment")
public class GateAppointment extends BaseEntity {

    private String appointmentNo;

    private String direction;

    private String containerNo;

    private String containerType;

    private String loadStatus;

    private String truckPlate;

    private String driverName;

    private String driverPhone;

    private String shippingLineCode;

    private String cargoOwner;

    private String blNo;

    private String voyageNo;

    private LocalDateTime appointmentTime;

    private LocalDateTime validFrom;

    private LocalDateTime validTo;

    private String status;

    private String eirNo;

    private String billNos;

    private String remark;
}

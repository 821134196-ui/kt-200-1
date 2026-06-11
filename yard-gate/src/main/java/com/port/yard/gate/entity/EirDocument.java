package com.port.yard.gate.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_eir_document")
public class EirDocument extends BaseEntity {

    private String eirNo;

    private String direction;

    private String containerNo;

    private String containerType;

    private String loadStatus;

    private String sealNo;

    private String ownerCode;

    private String shippingLineCode;

    private String cargoOwner;

    private String blNo;

    private String truckPlate;

    private String driverName;

    private BigDecimal tareWeight;

    private BigDecimal cargoWeight;

    private BigDecimal grossWeight;

    private String damageBefore;

    private String damageAfter;

    private String temperature;

    private String operatorIn;

    private String operatorOut;

    private LocalDateTime inTime;

    private LocalDateTime outTime;

    private String gateInNo;

    private String gateOutNo;

    private String yardSlotIn;

    private String yardSlotOut;

    private String status;

    private String remark;
}

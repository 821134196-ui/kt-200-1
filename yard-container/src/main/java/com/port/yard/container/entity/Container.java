package com.port.yard.container.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import com.port.yard.common.enums.ContainerStatusEnum;
import com.port.yard.common.enums.ContainerTypeEnum;
import com.port.yard.common.enums.LoadStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_container")
public class Container extends BaseEntity {

    private String containerNo;

    private String containerType;

    private String loadStatus;

    private String containerStatus;

    private String sealNo;

    private String ownerCode;

    private String ownerName;

    private String shippingLineCode;

    private String shippingLineName;

    private String cargoOwner;

    private String blNo;

    private Boolean dangerousFlag;

    private String imoClass;

    private String unNo;

    private BigDecimal tareWeight;

    private BigDecimal cargoWeight;

    private BigDecimal grossWeight;

    private String cargoDesc;

    private Integer temperature;

    private String pol;

    private String pod;

    private String finalDest;

    private String voyageNo;

    private LocalDate etaDate;

    private LocalDate etdDate;

    private LocalDateTime inTime;

    private LocalDateTime outTime;

    private String currentSlot;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private String remark;
}

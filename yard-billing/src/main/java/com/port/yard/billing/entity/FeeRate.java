package com.port.yard.billing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_fee_rate")
public class FeeRate extends BaseEntity {

    private String feeCode;

    private String feeName;

    private String feeType;

    private String containerType;

    private String loadStatus;

    private String customerCode;

    private String shippingLineCode;

    private BigDecimal unitPrice;

    private String unit;

    private BigDecimal freeQty;

    private String freeUnit;

    private BigDecimal step1Rate;

    private Integer step1Start;

    private Integer step1End;

    private BigDecimal step2Rate;

    private Integer step2Start;

    private Integer step2End;

    private BigDecimal step3Rate;

    private Integer step3Start;

    private Boolean active;

    private String remark;
}

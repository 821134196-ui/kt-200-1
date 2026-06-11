package com.port.yard.billing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_fee_transaction")
public class FeeTransaction extends BaseEntity {

    private String txnNo;

    private String feeType;

    private String feeCode;

    private String customerCode;

    private String customerName;

    private String shippingLineCode;

    private String containerNo;

    private String containerType;

    private String loadStatus;

    private BigDecimal quantity;

    private String unit;

    private BigDecimal unitPrice;

    private BigDecimal amount;

    private String currency;

    private LocalDate feeDate;

    private Integer storageDays;

    private Integer freeDays;

    private Integer overDays;

    private String refModule;

    private String refOrderNo;

    private String status;

    private String invoiceNo;

    private String remark;
}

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
@TableName("t_billing_invoice")
public class BillingInvoice extends BaseEntity {

    private String invoiceNo;

    private String customerCode;

    private String customerName;

    private String billingPeriod;

    private LocalDate periodStart;

    private LocalDate periodEnd;

    private Integer txnCount;

    private BigDecimal subTotal;

    private BigDecimal taxRate;

    private BigDecimal taxAmount;

    private BigDecimal totalAmount;

    private BigDecimal paidAmount;

    private BigDecimal balance;

    private String status;

    private LocalDate dueDate;

    private LocalDateTime issueTime;

    private LocalDateTime paidTime;

    private String paymentMethod;

    private String remark;
}

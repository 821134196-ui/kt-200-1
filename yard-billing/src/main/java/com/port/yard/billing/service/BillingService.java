package com.port.yard.billing.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.port.yard.common.constant.YardConstants;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.common.result.PageResult;
import com.port.yard.billing.calc.FeeCalculator;
import com.port.yard.billing.entity.BillingInvoice;
import com.port.yard.billing.entity.FeeRate;
import com.port.yard.billing.entity.FeeTransaction;
import com.port.yard.billing.mapper.BillingInvoiceMapper;
import com.port.yard.billing.mapper.FeeRateMapper;
import com.port.yard.billing.mapper.FeeTransactionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService {

    private final FeeRateMapper rateMapper;
    private final FeeTransactionMapper txnMapper;
    private final BillingInvoiceMapper invoiceMapper;
    private final FeeCalculator feeCalculator;

    @Transactional(rollbackFor = Exception.class)
    public Long createFeeRate(FeeRate rate) {
        rateMapper.insert(rate);
        return rate.getId();
    }

    public PageResult<FeeRate> queryFeeRates(String feeType, String containerType,
                                             String shippingLineCode, Boolean active,
                                             Long current, Long size) {
        LambdaQueryWrapper<FeeRate> qw = new LambdaQueryWrapper<>();
        if (feeType != null) qw.eq(FeeRate::getFeeType, feeType);
        if (containerType != null) qw.eq(FeeRate::getContainerType, containerType);
        if (shippingLineCode != null) qw.eq(FeeRate::getShippingLineCode, shippingLineCode);
        if (active != null) qw.eq(FeeRate::getActive, active);
        qw.orderByAsc(FeeRate::getFeeType, FeeRate::getFeeCode);
        Page<FeeRate> p = rateMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    @Transactional(rollbackFor = Exception.class)
    public FeeTransaction generateStorageFee(String containerNo, LocalDate calcDate) {
        FeeTransaction txn = feeCalculator.calcStorageFee(containerNo, calcDate);
        if (txn != null) {
            long cnt = txnMapper.selectCount(new LambdaQueryWrapper<FeeTransaction>()
                    .eq(FeeTransaction::getContainerNo, containerNo)
                    .eq(FeeTransaction::getFeeType, txn.getFeeType())
                    .eq(FeeTransaction::getFeeDate, calcDate));
            if (cnt == 0) {
                txnMapper.insert(txn);
            }
        }
        return txn;
    }

    @Transactional(rollbackFor = Exception.class)
    public FeeTransaction generateLoadingFee(String containerNo, String operationType,
                                             String refOrderNo, LocalDateTime operationTime) {
        FeeTransaction txn = feeCalculator.calcLoadingFee(containerNo, operationType, refOrderNo, operationTime);
        txnMapper.insert(txn);
        return txn;
    }

    @Transactional(rollbackFor = Exception.class)
    public FeeTransaction generateShiftingFee(String containerNo, int shiftCount,
                                              String refOrderNo, LocalDateTime operationTime) {
        FeeTransaction txn = feeCalculator.calcShiftingFee(containerNo, shiftCount, refOrderNo, operationTime);
        txnMapper.insert(txn);
        return txn;
    }

    @Transactional(rollbackFor = Exception.class)
    public FeeTransaction generateLiftingFee(String containerNo, String refOrderNo, LocalDateTime operationTime) {
        FeeTransaction txn = feeCalculator.calcLiftingFee(containerNo, refOrderNo, operationTime);
        txnMapper.insert(txn);
        return txn;
    }

    public PageResult<FeeTransaction> queryTransactions(String customerCode, String shippingLineCode,
                                                        String containerNo, String feeType,
                                                        String status, String invoiceNo,
                                                        LocalDate feeDateFrom, LocalDate feeDateTo,
                                                        Long current, Long size) {
        LambdaQueryWrapper<FeeTransaction> qw = new LambdaQueryWrapper<>();
        if (customerCode != null) qw.like(FeeTransaction::getCustomerCode, customerCode);
        if (shippingLineCode != null) qw.eq(FeeTransaction::getShippingLineCode, shippingLineCode);
        if (containerNo != null) qw.like(FeeTransaction::getContainerNo, containerNo);
        if (feeType != null) qw.eq(FeeTransaction::getFeeType, feeType);
        if (status != null) qw.eq(FeeTransaction::getStatus, status);
        if (invoiceNo != null) qw.eq(FeeTransaction::getInvoiceNo, invoiceNo);
        if (feeDateFrom != null) qw.ge(FeeTransaction::getFeeDate, feeDateFrom);
        if (feeDateTo != null) qw.le(FeeTransaction::getFeeDate, feeDateTo);
        qw.orderByDesc(FeeTransaction::getFeeDate, FeeTransaction::getCreateTime);
        Page<FeeTransaction> p = txnMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    @Transactional(rollbackFor = Exception.class)
    public String generateInvoice(String customerCode, LocalDate periodStart, LocalDate periodEnd) {
        List<FeeTransaction> unbilled = txnMapper.selectList(new LambdaQueryWrapper<FeeTransaction>()
                .eq(FeeTransaction::getCustomerCode, customerCode)
                .eq(FeeTransaction::getStatus, "UNBILLED")
                .ge(FeeTransaction::getFeeDate, periodStart)
                .le(FeeTransaction::getFeeDate, periodEnd));
        if (unbilled.isEmpty()) {
            throw new BusinessException("该客户账期内无可开票费用");
        }

        String invoiceNo = "INV" + IdUtil.fastSimpleUUID().substring(0, 10).toUpperCase();
        BigDecimal subTotal = unbilled.stream()
                .map(FeeTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxRate = new BigDecimal("0.06");
        BigDecimal taxAmount = subTotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subTotal.add(taxAmount);

        BillingInvoice inv = new BillingInvoice();
        inv.setInvoiceNo(invoiceNo);
        inv.setCustomerCode(customerCode);
        inv.setCustomerName(unbilled.get(0).getCustomerName());
        inv.setBillingPeriod(periodStart + " ~ " + periodEnd);
        inv.setPeriodStart(periodStart);
        inv.setPeriodEnd(periodEnd);
        inv.setTxnCount(unbilled.size());
        inv.setSubTotal(subTotal);
        inv.setTaxRate(taxRate);
        inv.setTaxAmount(taxAmount);
        inv.setTotalAmount(total);
        inv.setPaidAmount(BigDecimal.ZERO);
        inv.setBalance(total);
        inv.setStatus("ISSUED");
        inv.setIssueTime(LocalDateTime.now());
        inv.setDueDate(periodEnd.plusDays(30));
        invoiceMapper.insert(inv);

        unbilled.forEach(t -> {
            t.setStatus("BILLED");
            t.setInvoiceNo(invoiceNo);
            txnMapper.updateById(t);
        });

        log.info("生成账单: invoiceNo={}, customer={}, 笔数={}, 总金额={}",
                invoiceNo, customerCode, unbilled.size(), total);
        return invoiceNo;
    }

    public BillingInvoice getInvoice(String invoiceNo) {
        BillingInvoice inv = invoiceMapper.selectOne(new LambdaQueryWrapper<BillingInvoice>()
                .eq(BillingInvoice::getInvoiceNo, invoiceNo));
        if (inv == null) throw new BusinessException("账单不存在");
        return inv;
    }

    public List<FeeTransaction> getInvoiceDetails(String invoiceNo) {
        return txnMapper.selectList(new LambdaQueryWrapper<FeeTransaction>()
                .eq(FeeTransaction::getInvoiceNo, invoiceNo)
                .orderByAsc(FeeTransaction::getFeeDate));
    }

    public PageResult<BillingInvoice> queryInvoices(String customerCode, String status,
                                                    LocalDate periodStart, LocalDate periodEnd,
                                                    Long current, Long size) {
        LambdaQueryWrapper<BillingInvoice> qw = new LambdaQueryWrapper<>();
        if (customerCode != null) qw.like(BillingInvoice::getCustomerCode, customerCode);
        if (status != null) qw.eq(BillingInvoice::getStatus, status);
        if (periodStart != null) qw.ge(BillingInvoice::getPeriodStart, periodStart);
        if (periodEnd != null) qw.le(BillingInvoice::getPeriodEnd, periodEnd);
        qw.orderByDesc(BillingInvoice::getIssueTime);
        Page<BillingInvoice> p = invoiceMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean payInvoice(String invoiceNo, BigDecimal amount, String paymentMethod) {
        BillingInvoice inv = getInvoice(invoiceNo);
        if (!"ISSUED".equals(inv.getStatus()) && !"PARTIAL".equals(inv.getStatus())) {
            throw new BusinessException("账单状态不允许支付");
        }
        BigDecimal newPaid = inv.getPaidAmount().add(amount);
        if (newPaid.compareTo(inv.getTotalAmount()) > 0) {
            throw new BusinessException("支付金额超过账单总额");
        }
        inv.setPaidAmount(newPaid);
        inv.setBalance(inv.getTotalAmount().subtract(newPaid));
        inv.setPaidTime(LocalDateTime.now());
        inv.setPaymentMethod(paymentMethod);
        if (inv.getBalance().compareTo(BigDecimal.ZERO) == 0) {
            inv.setStatus("PAID");
        } else {
            inv.setStatus("PARTIAL");
        }
        invoiceMapper.updateById(inv);
        log.info("账单支付: invoiceNo={}, 支付={}, 余额={}", invoiceNo, amount, inv.getBalance());
        return true;
    }

    public Map<String, Object> getReconciliationReport(String customerCode, LocalDate periodStart, LocalDate periodEnd) {
        LambdaQueryWrapper<FeeTransaction> qw = new LambdaQueryWrapper<>();
        if (customerCode != null) qw.eq(FeeTransaction::getCustomerCode, customerCode);
        qw.ge(FeeTransaction::getFeeDate, periodStart);
        qw.le(FeeTransaction::getFeeDate, periodEnd);
        List<FeeTransaction> txns = txnMapper.selectList(qw);

        Map<String, BigDecimal> byFeeType = txns.stream()
                .collect(Collectors.groupingBy(FeeTransaction::getFeeType,
                        Collectors.reducing(BigDecimal.ZERO, FeeTransaction::getAmount, BigDecimal::add)));

        Map<String, BigDecimal> byShippingLine = txns.stream()
                .filter(t -> t.getShippingLineCode() != null)
                .collect(Collectors.groupingBy(FeeTransaction::getShippingLineCode,
                        Collectors.reducing(BigDecimal.ZERO, FeeTransaction::getAmount, BigDecimal::add)));

        BigDecimal total = txns.stream()
                .map(FeeTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long billedCount = txns.stream().filter(t -> "BILLED".equals(t.getStatus())).count();
        long unbilledCount = txns.stream().filter(t -> "UNBILLED".equals(t.getStatus())).count();

        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("customerCode", customerCode);
        result.put("period", periodStart + " ~ " + periodEnd);
        result.put("totalTxns", txns.size());
        result.put("billedCount", billedCount);
        result.put("unbilledCount", unbilledCount);
        result.put("totalAmount", total);
        result.put("byFeeType", byFeeType);
        result.put("byShippingLine", byShippingLine);
        return result;
    }
}

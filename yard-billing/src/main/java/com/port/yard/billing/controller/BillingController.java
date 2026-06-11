package com.port.yard.billing.controller;

import com.port.yard.common.result.PageResult;
import com.port.yard.common.result.Result;
import com.port.yard.billing.entity.BillingInvoice;
import com.port.yard.billing.entity.FeeRate;
import com.port.yard.billing.entity.FeeTransaction;
import com.port.yard.billing.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Tag(name = "计费对账", description = "费率配置、费用生成、账单与对账")
@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @PostMapping("/rate")
    @Operation(summary = "创建费率配置(支持阶梯费率)")
    public Result<Long> createFeeRate(@RequestBody FeeRate rate) {
        return Result.success(billingService.createFeeRate(rate));
    }

    @GetMapping("/rates")
    @Operation(summary = "分页查询费率配置")
    public Result<PageResult<FeeRate>> queryFeeRates(
            @RequestParam(required = false) String feeType,
            @RequestParam(required = false) String containerType,
            @RequestParam(required = false) String shippingLineCode,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(billingService.queryFeeRates(feeType, containerType, shippingLineCode, active, current, size));
    }

    @PostMapping("/txn/storage/{containerNo}")
    @Operation(summary = "生成堆存费(含超期费阶梯计算)")
    public Result<FeeTransaction> generateStorageFee(
            @PathVariable String containerNo,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate calcDate) {
        return Result.success(billingService.generateStorageFee(containerNo, calcDate));
    }

    @PostMapping("/txn/loading/{containerNo}")
    @Operation(summary = "生成装卸费")
    public Result<FeeTransaction> generateLoadingFee(
            @PathVariable String containerNo,
            @RequestParam String operationType,
            @RequestParam(required = false) String refOrderNo,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime operationTime) {
        return Result.success(billingService.generateLoadingFee(containerNo, operationType,
                refOrderNo, operationTime == null ? LocalDateTime.now() : operationTime));
    }

    @PostMapping("/txn/shifting/{containerNo}")
    @Operation(summary = "生成搬移费(翻箱费)")
    public Result<FeeTransaction> generateShiftingFee(
            @PathVariable String containerNo,
            @RequestParam(defaultValue = "1") int shiftCount,
            @RequestParam(required = false) String refOrderNo,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime operationTime) {
        return Result.success(billingService.generateShiftingFee(containerNo, shiftCount,
                refOrderNo, operationTime == null ? LocalDateTime.now() : operationTime));
    }

    @PostMapping("/txn/lifting/{containerNo}")
    @Operation(summary = "生成吊箱费")
    public Result<FeeTransaction> generateLiftingFee(
            @PathVariable String containerNo,
            @RequestParam(required = false) String refOrderNo,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime operationTime) {
        return Result.success(billingService.generateLiftingFee(containerNo,
                refOrderNo, operationTime == null ? LocalDateTime.now() : operationTime));
    }

    @GetMapping("/txns")
    @Operation(summary = "分页查询费用明细")
    public Result<PageResult<FeeTransaction>> queryTransactions(
            @RequestParam(required = false) String customerCode,
            @RequestParam(required = false) String shippingLineCode,
            @RequestParam(required = false) String containerNo,
            @RequestParam(required = false) String feeType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String invoiceNo,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate feeDateFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate feeDateTo,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(billingService.queryTransactions(customerCode, shippingLineCode,
                containerNo, feeType, status, invoiceNo, feeDateFrom, feeDateTo, current, size));
    }

    @PostMapping("/invoice")
    @Operation(summary = "生成客户账单(对账开票)")
    public Result<String> generateInvoice(
            @Parameter(description = "客户代码") @RequestParam String customerCode,
            @Parameter(description = "账期开始") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate periodStart,
            @Parameter(description = "账期结束") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate periodEnd) {
        return Result.success(billingService.generateInvoice(customerCode, periodStart, periodEnd));
    }

    @GetMapping("/invoice/{invoiceNo}")
    @Operation(summary = "查询账单")
    public Result<BillingInvoice> getInvoice(@PathVariable String invoiceNo) {
        return Result.success(billingService.getInvoice(invoiceNo));
    }

    @GetMapping("/invoice/{invoiceNo}/details")
    @Operation(summary = "查询账单费用明细")
    public Result<List<FeeTransaction>> getInvoiceDetails(@PathVariable String invoiceNo) {
        return Result.success(billingService.getInvoiceDetails(invoiceNo));
    }

    @GetMapping("/invoices")
    @Operation(summary = "分页查询账单")
    public Result<PageResult<BillingInvoice>> queryInvoices(
            @RequestParam(required = false) String customerCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate periodStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate periodEnd,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(billingService.queryInvoices(customerCode, status, periodStart, periodEnd, current, size));
    }

    @PostMapping("/invoice/{invoiceNo}/pay")
    @Operation(summary = "支付账单")
    public Result<Boolean> payInvoice(
            @PathVariable String invoiceNo,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false, defaultValue = "BANK") String paymentMethod) {
        return Result.success(billingService.payInvoice(invoiceNo, amount, paymentMethod));
    }

    @GetMapping("/reconciliation")
    @Operation(summary = "客户对账报表")
    public Result<Map<String, Object>> getReconciliationReport(
            @RequestParam(required = false) String customerCode,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate periodStart,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate periodEnd) {
        return Result.success(billingService.getReconciliationReport(customerCode, periodStart, periodEnd));
    }
}

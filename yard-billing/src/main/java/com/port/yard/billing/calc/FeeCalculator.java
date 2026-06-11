package com.port.yard.billing.calc;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.port.yard.common.constant.YardConstants;
import com.port.yard.common.enums.FeeTypeEnum;
import com.port.yard.common.enums.LoadStatusEnum;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.billing.entity.FeeRate;
import com.port.yard.billing.entity.FeeTransaction;
import com.port.yard.billing.mapper.FeeRateMapper;
import com.port.yard.billing.mapper.FeeTransactionMapper;
import com.port.yard.container.entity.Container;
import com.port.yard.container.service.ContainerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class FeeCalculator {

    private final FeeRateMapper rateMapper;
    private final FeeTransactionMapper txnMapper;
    private final ContainerService containerService;

    public FeeTransaction calcStorageFee(String containerNo, LocalDate calcDate) {
        Container c = containerService.getByNo(containerNo);
        if (c.getInTime() == null) {
            throw new BusinessException("箱子未进场，无法计算堆存费");
        }

        int totalDays = (int) ChronoUnit.DAYS.between(c.getInTime().toLocalDate(), calcDate) + 1;
        int freeDays = resolveFreeDays(c.getLoadStatus(), c.getShippingLineCode());
        int overDays = Math.max(0, totalDays - freeDays);

        if (overDays <= 0) {
            log.info("免堆期内: container={}, 总天数={}, 免堆={}", containerNo, totalDays, freeDays);
            return null;
        }

        FeeRate rate = findRate(FeeTypeEnum.STORAGE.getCode(), c);
        if (rate == null) {
            rate = findRate(FeeTypeEnum.STORAGE.getCode(), null);
        }
        if (rate == null) {
            throw new BusinessException("未配置堆存费费率");
        }

        BigDecimal normalAmount = BigDecimal.ZERO;
        BigDecimal overAmount = BigDecimal.ZERO;

        if (freeDays > 0 && rate.getFreeQty() != null && rate.getFreeQty().intValue() > 0) {
            int chargeableNormal = Math.min(freeDays, Math.max(0, totalDays - rate.getFreeQty().intValue()));
            normalAmount = rate.getUnitPrice()
                    .multiply(BigDecimal.valueOf(chargeableNormal))
                    .multiply(resolveContainerTypeMultiplier(c.getContainerType()));
        }

        if (overDays > 0) {
            overAmount = calcStepFee(overDays, rate)
                    .multiply(resolveContainerTypeMultiplier(c.getContainerType()));
        }

        BigDecimal total = normalAmount.add(overAmount).setScale(2, RoundingMode.HALF_UP);

        FeeTransaction txn = new FeeTransaction();
        txn.setTxnNo("FT" + IdUtil.fastSimpleUUID().substring(0, 12).toUpperCase());
        txn.setFeeType(overDays > 0 ? FeeTypeEnum.OVER_STORAGE.getCode() : FeeTypeEnum.STORAGE.getCode());
        txn.setFeeCode(rate.getFeeCode());
        txn.setCustomerCode(c.getCargoOwner());
        txn.setShippingLineCode(c.getShippingLineCode());
        txn.setContainerNo(containerNo);
        txn.setContainerType(c.getContainerType());
        txn.setLoadStatus(c.getLoadStatus());
        txn.setQuantity(BigDecimal.valueOf(totalDays));
        txn.setUnit("DAY");
        txn.setUnitPrice(rate.getUnitPrice());
        txn.setAmount(total);
        txn.setCurrency("CNY");
        txn.setFeeDate(calcDate);
        txn.setStorageDays(totalDays);
        txn.setFreeDays(freeDays);
        txn.setOverDays(overDays);
        txn.setRefModule("STORAGE");
        txn.setStatus("UNBILLED");
        return txn;
    }

    public FeeTransaction calcLoadingFee(String containerNo, String operationType,
                                         String refOrderNo, LocalDateTime operationTime) {
        Container c = containerService.getByNo(containerNo);
        FeeRate rate = findRate(FeeTypeEnum.LOADING.getCode(), c);
        if (rate == null) throw new BusinessException("未配置装卸费费率");

        BigDecimal qty = resolveContainerTypeMultiplier(c.getContainerType());
        BigDecimal amount = rate.getUnitPrice().multiply(qty).setScale(2, RoundingMode.HALF_UP);

        FeeTransaction txn = new FeeTransaction();
        txn.setTxnNo("FT" + IdUtil.fastSimpleUUID().substring(0, 12).toUpperCase());
        txn.setFeeType(FeeTypeEnum.LOADING.getCode());
        txn.setFeeCode(rate.getFeeCode());
        txn.setCustomerCode(c.getCargoOwner());
        txn.setShippingLineCode(c.getShippingLineCode());
        txn.setContainerNo(containerNo);
        txn.setContainerType(c.getContainerType());
        txn.setLoadStatus(c.getLoadStatus());
        txn.setQuantity(qty);
        txn.setUnit(rate.getUnit());
        txn.setUnitPrice(rate.getUnitPrice());
        txn.setAmount(amount);
        txn.setCurrency("CNY");
        txn.setFeeDate(operationTime.toLocalDate());
        txn.setRefModule(operationType);
        txn.setRefOrderNo(refOrderNo);
        txn.setStatus("UNBILLED");
        return txn;
    }

    public FeeTransaction calcShiftingFee(String containerNo, int shiftCount,
                                          String refOrderNo, LocalDateTime operationTime) {
        Container c = containerService.getByNo(containerNo);
        FeeRate rate = findRate(FeeTypeEnum.SHIFTING.getCode(), c);
        if (rate == null) throw new BusinessException("未配置搬移费费率");

        BigDecimal qty = BigDecimal.valueOf(shiftCount)
                .multiply(resolveContainerTypeMultiplier(c.getContainerType()));
        BigDecimal amount = rate.getUnitPrice().multiply(qty).setScale(2, RoundingMode.HALF_UP);

        FeeTransaction txn = new FeeTransaction();
        txn.setTxnNo("FT" + IdUtil.fastSimpleUUID().substring(0, 12).toUpperCase());
        txn.setFeeType(FeeTypeEnum.SHIFTING.getCode());
        txn.setFeeCode(rate.getFeeCode());
        txn.setCustomerCode(c.getCargoOwner());
        txn.setShippingLineCode(c.getShippingLineCode());
        txn.setContainerNo(containerNo);
        txn.setContainerType(c.getContainerType());
        txn.setLoadStatus(c.getLoadStatus());
        txn.setQuantity(qty);
        txn.setUnit("MOVE");
        txn.setUnitPrice(rate.getUnitPrice());
        txn.setAmount(amount);
        txn.setCurrency("CNY");
        txn.setFeeDate(operationTime.toLocalDate());
        txn.setRefModule("SHIFTING");
        txn.setRefOrderNo(refOrderNo);
        txn.setStatus("UNBILLED");
        return txn;
    }

    public FeeTransaction calcLiftingFee(String containerNo, String refOrderNo, LocalDateTime operationTime) {
        Container c = containerService.getByNo(containerNo);
        FeeRate rate = findRate(FeeTypeEnum.LIFTING.getCode(), c);
        if (rate == null) throw new BusinessException("未配置吊箱费费率");

        BigDecimal qty = resolveContainerTypeMultiplier(c.getContainerType());
        BigDecimal amount = rate.getUnitPrice().multiply(qty).setScale(2, RoundingMode.HALF_UP);

        FeeTransaction txn = new FeeTransaction();
        txn.setTxnNo("FT" + IdUtil.fastSimpleUUID().substring(0, 12).toUpperCase());
        txn.setFeeType(FeeTypeEnum.LIFTING.getCode());
        txn.setFeeCode(rate.getFeeCode());
        txn.setCustomerCode(c.getCargoOwner());
        txn.setShippingLineCode(c.getShippingLineCode());
        txn.setContainerNo(containerNo);
        txn.setContainerType(c.getContainerType());
        txn.setLoadStatus(c.getLoadStatus());
        txn.setQuantity(qty);
        txn.setUnit("LIFT");
        txn.setUnitPrice(rate.getUnitPrice());
        txn.setAmount(amount);
        txn.setCurrency("CNY");
        txn.setFeeDate(operationTime.toLocalDate());
        txn.setRefModule("LIFTING");
        txn.setRefOrderNo(refOrderNo);
        txn.setStatus("UNBILLED");
        return txn;
    }

    private FeeRate findRate(String feeType, Container c) {
        LambdaQueryWrapper<FeeRate> qw = new LambdaQueryWrapper<>();
        qw.eq(FeeRate::getFeeType, feeType);
        qw.eq(FeeRate::getActive, true);
        if (c != null) {
            if (c.getContainerType() != null) {
                qw.and(w -> w.eq(FeeRate::getContainerType, c.getContainerType())
                        .or().isNull(FeeRate::getContainerType));
            }
            if (c.getLoadStatus() != null) {
                qw.and(w -> w.eq(FeeRate::getLoadStatus, c.getLoadStatus())
                        .or().isNull(FeeRate::getLoadStatus));
            }
            if (c.getShippingLineCode() != null) {
                qw.and(w -> w.eq(FeeRate::getShippingLineCode, c.getShippingLineCode())
                        .or().isNull(FeeRate::getShippingLineCode));
            }
        }
        qw.orderByDesc(FeeRate::getShippingLineCode, FeeRate::getContainerType, FeeRate::getLoadStatus);
        return rateMapper.selectList(qw).stream().findFirst().orElse(null);
    }

    private BigDecimal calcStepFee(int overDays, FeeRate rate) {
        BigDecimal total = BigDecimal.ZERO;
        int remaining = overDays;

        if (rate.getStep1Rate() != null && rate.getStep1Start() != null) {
            int stepEnd = rate.getStep1End() != null ? rate.getStep1End() : Integer.MAX_VALUE;
            int daysInStep = Math.max(0, Math.min(remaining, stepEnd - rate.getStep1Start() + 1));
            total = total.add(rate.getStep1Rate().multiply(BigDecimal.valueOf(daysInStep)));
            remaining -= daysInStep;
        }

        if (remaining > 0 && rate.getStep2Rate() != null && rate.getStep2Start() != null) {
            int stepEnd = rate.getStep2End() != null ? rate.getStep2End() : Integer.MAX_VALUE;
            int daysInStep = Math.max(0, Math.min(remaining, stepEnd - rate.getStep2Start() + 1));
            total = total.add(rate.getStep2Rate().multiply(BigDecimal.valueOf(daysInStep)));
            remaining -= daysInStep;
        }

        if (remaining > 0 && rate.getStep3Rate() != null) {
            total = total.add(rate.getStep3Rate().multiply(BigDecimal.valueOf(remaining)));
        }

        if (total.equals(BigDecimal.ZERO) && rate.getUnitPrice() != null) {
            total = rate.getUnitPrice().multiply(BigDecimal.valueOf(overDays));
        }
        return total;
    }

    private int resolveFreeDays(String loadStatus, String shippingLineCode) {
        return LoadStatusEnum.LOADED.getCode().equals(loadStatus)
                ? Integer.parseInt(YardConstants.FREE_STORAGE_DAYS_LOADED)
                : Integer.parseInt(YardConstants.FREE_STORAGE_DAYS_EMPTY);
    }

    private BigDecimal resolveContainerTypeMultiplier(String type) {
        if (type == null) return BigDecimal.ONE;
        return type.startsWith("4") ? new BigDecimal("1.5") : BigDecimal.ONE;
    }
}

package com.port.yard.yard.algorithm;

import cn.hutool.core.util.StrUtil;
import com.port.yard.common.constant.YardConstants;
import com.port.yard.common.enums.LoadStatusEnum;
import com.port.yard.common.enums.YardZoneTypeEnum;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.container.service.ContainerService;
import com.port.yard.yard.entity.YardSlot;
import com.port.yard.yard.mapper.YardSlotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlotAllocator {

    private final YardSlotMapper slotMapper;
    private final ContainerService containerService;

    public SlotAllocation allocate(String containerNo, AllocateContext ctx) {
        var container = containerService.getByNo(containerNo);

        YardZoneTypeEnum targetZoneType = resolveZoneType(container.getLoadStatus(),
                Boolean.TRUE.equals(container.getDangerousFlag()),
                container.getTemperature() != null);

        List<YardSlot> candidates = slotMapper.selectList(null).stream()
                .filter(s -> Boolean.FALSE.equals(s.getOccupied()))
                .filter(s -> Boolean.FALSE.equals(s.getLocked()))
                .filter(s -> matchZoneType(s, targetZoneType))
                .filter(s -> matchContainerType(s, container.getContainerType()))
                .filter(s -> matchLoadStatus(s, container.getLoadStatus()))
                .filter(s -> checkDangerousAllowed(s, Boolean.TRUE.equals(container.getDangerousFlag())))
                .filter(s -> checkReeferOutlet(s, container.getTemperature() != null))
                .filter(s -> checkWeightLimit(s, container.getGrossWeight()))
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            throw new BusinessException("无可用堆位，请检查堆场配置");
        }

        List<SlotScore> scored = candidates.stream()
                .map(slot -> score(slot, container, ctx, targetZoneType))
                .sorted(Comparator.comparingInt(SlotScore::total).reversed()
                        .thenComparing(SlotScore::getSlotCode))
                .toList();

        SlotScore best = scored.get(0);
        log.info("堆位分配: container={}, 候选数={}, 最优={}, 分数={}, 原因={}",
                containerNo, scored.size(), best.getSlotCode(), best.total(), best.getReasons());

        SlotAllocation allocation = new SlotAllocation();
        allocation.setContainerNo(containerNo);
        allocation.setSlotCode(best.getSlotCode());
        allocation.setZoneType(targetZoneType.getCode());
        allocation.setScore(best.total());
        allocation.setReasons(best.getReasons());
        allocation.setAlternatives(scored.stream()
                .skip(1).limit(5)
                .map(s -> new SlotAllocation.Alternative(s.getSlotCode(), s.total()))
                .collect(Collectors.toList()));
        return allocation;
    }

    private SlotScore score(YardSlot slot, com.port.yard.container.entity.Container c,
                            AllocateContext ctx, YardZoneTypeEnum targetZone) {
        SlotScore s = new SlotScore();
        s.setSlotCode(slot.getSlotCode());
        s.setBaseScore(100);

        if (targetZone.getCode().equals(slot.getZoneType())) {
            s.setZoneTypeBonus(50);
            s.getReasons().add("区域类型匹配:" + targetZone.getDesc());
        } else if (YardZoneTypeEnum.TEMP.getCode().equals(slot.getZoneType())) {
            s.setZoneTypeBonus(10);
            s.getReasons().add("临时堆放区");
        } else {
            s.setZoneTypeBonus(-30);
            s.getReasons().add("区域类型不完全匹配");
        }

        if (StrUtil.isBlank(slot.getRestrictedContainerType())
                || slot.getRestrictedContainerType().equals(c.getContainerType())) {
            s.setContainerTypeBonus(30);
            s.getReasons().add("箱型兼容");
        }

        if (LoadStatusEnum.LOADED.getCode().equals(c.getLoadStatus())) {
            int wd = switch (slot.getTier()) {
                case 1, 2 -> c.getGrossWeight() != null && c.getGrossWeight().doubleValue() > 25 ? 25 : 15;
                case 3, 4 -> c.getGrossWeight() != null && c.getGrossWeight().doubleValue() <= 25 ? 25 : 10;
                default -> 5;
            };
            s.setWeightDistribution(wd);
            s.getReasons().add("配重层数: " + slot.getTier());
        } else {
            s.setWeightDistribution(slot.getTier() == 4 || slot.getTier() == 5 ? 25 : 15);
            s.getReasons().add("空箱高层堆放: " + slot.getTier());
        }

        if (StrUtil.isNotBlank(ctx.getVoyageNo()) && StrUtil.isNotBlank(slot.getVoyageNo())
                && ctx.getVoyageNo().equals(slot.getVoyageNo())) {
            s.setShipVoyageBonus(40);
            s.getReasons().add("同航次集中堆放");
        }

        if (slot.getTier() == 1) {
            s.setLowestTierBonus(30);
            s.getReasons().add("底层优先");
        } else if (slot.getTier() == 2) {
            s.setLowestTierBonus(20);
        }

        return s;
    }

    private YardZoneTypeEnum resolveZoneType(String loadStatus, boolean dangerous, boolean reefer) {
        if (dangerous) return YardZoneTypeEnum.DANGEROUS;
        if (reefer) return YardZoneTypeEnum.REEFER;
        return LoadStatusEnum.LOADED.getCode().equals(loadStatus)
                ? YardZoneTypeEnum.HEAVY : YardZoneTypeEnum.EMPTY;
    }

    private boolean matchZoneType(YardSlot s, YardZoneTypeEnum target) {
        if (target.getCode().equals(s.getZoneType())) return true;
        return YardZoneTypeEnum.TEMP.getCode().equals(s.getZoneType());
    }

    private boolean matchContainerType(YardSlot s, String type) {
        if (StrUtil.isBlank(s.getRestrictedContainerType())) return true;
        return s.getRestrictedContainerType().equals(type);
    }

    private boolean matchLoadStatus(YardSlot s, String status) {
        if (StrUtil.isBlank(s.getRestrictedLoadStatus())) return true;
        return s.getRestrictedLoadStatus().equals(status);
    }

    private boolean checkDangerousAllowed(YardSlot s, boolean dangerous) {
        if (!dangerous) return true;
        return Boolean.TRUE.equals(s.getDangerousAllowed());
    }

    private boolean checkReeferOutlet(YardSlot s, boolean reefer) {
        if (!reefer) return true;
        return Boolean.TRUE.equals(s.getReeferOutlet());
    }

    private boolean checkWeightLimit(YardSlot s, java.math.BigDecimal weight) {
        if (s.getMaxWeight() == null || weight == null) return true;
        return weight.doubleValue() <= s.getMaxWeight();
    }

    public List<OverContainer> findOverContainers(String slotCode) {
        YardSlot target = slotMapper.selectList(null).stream()
                .filter(s -> s.getSlotCode().equals(slotCode)).findFirst()
                .orElseThrow(() -> new BusinessException("目标堆位不存在: " + slotCode));

        List<YardSlot> all = slotMapper.selectList(null);
        List<OverContainer> result = new ArrayList<>();

        int bay = target.getBay();
        int row = target.getRow();

        for (YardSlot s : all) {
            if (s.getBay().equals(bay) && s.getRow().equals(row)
                    && s.getTier() > target.getTier()
                    && Boolean.TRUE.equals(s.getOccupied())) {
                OverContainer over = new OverContainer();
                over.setSlotCode(s.getSlotCode());
                over.setContainerNo(s.getContainerNo());
                over.setTier(s.getTier());
                result.add(over);
            }
        }
        result.sort(Comparator.comparingInt(OverContainer::getTier).reversed());
        return result;
    }

    @Data
    public static class AllocateContext {
        private String voyageNo;
        private String shippingLineCode;
        private String preferredZone;
    }

    @Data
    public static class OverContainer {
        private String slotCode;
        private String containerNo;
        private Integer tier;
    }
}

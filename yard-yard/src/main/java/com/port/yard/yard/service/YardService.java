package com.port.yard.yard.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.port.yard.common.annotation.DistributedLock;
import com.port.yard.common.constant.YardConstants;
import com.port.yard.common.enums.ContainerStatusEnum;
import com.port.yard.common.enums.TaskPriorityEnum;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.common.result.PageResult;
import com.port.yard.container.service.ContainerService;
import com.port.yard.yard.algorithm.SlotAllocation;
import com.port.yard.yard.algorithm.SlotAllocator;
import com.port.yard.yard.entity.ShiftOrder;
import com.port.yard.yard.entity.YardSlot;
import com.port.yard.yard.entity.YardZone;
import com.port.yard.yard.mapper.ShiftOrderMapper;
import com.port.yard.yard.mapper.YardSlotMapper;
import com.port.yard.yard.mapper.YardZoneMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class YardService {

    private final YardZoneMapper zoneMapper;
    private final YardSlotMapper slotMapper;
    private final ShiftOrderMapper shiftOrderMapper;
    private final SlotAllocator slotAllocator;
    private final ContainerService containerService;

    @Transactional(rollbackFor = Exception.class)
    public Long createZone(YardZone zone) {
        Long count = zoneMapper.selectCount(new LambdaQueryWrapper<YardZone>()
                .eq(YardZone::getZoneCode, zone.getZoneCode()));
        if (count > 0) throw new BusinessException("区域代码已存在");
        zoneMapper.insert(zone);
        generateSlots(zone);
        return zone.getId();
    }

    private void generateSlots(YardZone zone) {
        if (zone.getBayCount() == null || zone.getRowCount() == null || zone.getTierCount() == null) {
            return;
        }
        for (int bay = 1; bay <= zone.getBayCount(); bay++) {
            for (int row = 1; row <= zone.getRowCount(); row++) {
                for (int tier = 1; tier <= zone.getTierCount(); tier++) {
                    YardSlot slot = new YardSlot();
                    slot.setSlotCode(zone.getZoneCode() + YardConstants.SLOT_SEPARATOR
                            + String.format("%03d", bay) + YardConstants.SLOT_SEPARATOR
                            + String.format("%02d", row) + YardConstants.SLOT_SEPARATOR
                            + tier);
                    slot.setZoneCode(zone.getZoneCode());
                    slot.setZoneType(zone.getZoneType());
                    slot.setBay(bay);
                    slot.setRow(row);
                    slot.setTier(tier);
                    slot.setOccupied(false);
                    slot.setLocked(false);
                    slotMapper.insert(slot);
                }
            }
        }
        log.info("生成堆位: zone={}, 总数={}", zone.getZoneCode(),
                zone.getBayCount() * zone.getRowCount() * zone.getTierCount());
    }

    public List<YardZone> listZones() {
        return zoneMapper.selectList(new LambdaQueryWrapper<YardZone>()
                .orderByAsc(YardZone::getZoneCode));
    }

    public List<Map<String, Object>> getYardMap(String zoneCode) {
        List<YardSlot> slots = slotMapper.selectList(new LambdaQueryWrapper<YardSlot>()
                .eq(zoneCode != null, YardSlot::getZoneCode, zoneCode)
                .orderByAsc(YardSlot::getZoneCode, YardSlot::getBay, YardSlot::getRow, YardSlot::getTier));
        return slots.stream().collect(Collectors.groupingBy(
                s -> s.getZoneCode() + "-B" + String.format("%03d", s.getBay()),
                LinkedHashMap::new,
                Collectors.collectingAndThen(Collectors.toList(), this::buildBayView)
        )).entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("bayKey", e.getKey());
                    m.put("data", e.getValue());
                    return m;
                }).collect(Collectors.toList());
    }

    private List<Map<String, Object>> buildBayView(List<YardSlot> baySlots) {
        int maxTier = baySlots.stream().mapToInt(YardSlot::getTier).max().orElse(5);
        int maxRow = baySlots.stream().mapToInt(YardSlot::getRow).max().orElse(6);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int tier = maxTier; tier >= 1; tier--) {
            Map<String, Object> tierMap = new LinkedHashMap<>();
            tierMap.put("tier", tier);
            List<Map<String, Object>> cells = new ArrayList<>();
            for (int row = 1; row <= maxRow; row++) {
                final int r = row, t = tier;
                YardSlot s = baySlots.stream()
                        .filter(sl -> sl.getRow() == r && sl.getTier() == t)
                        .findFirst().orElse(null);
                Map<String, Object> cell = new LinkedHashMap<>();
                if (s != null) {
                    cell.put("slotCode", s.getSlotCode());
                    cell.put("occupied", s.getOccupied());
                    cell.put("locked", s.getLocked());
                    cell.put("containerNo", s.getContainerNo());
                    cell.put("containerType", s.getContainerType());
                    cell.put("loadStatus", s.getLoadStatus());
                }
                cells.add(cell);
            }
            tierMap.put("cells", cells);
            rows.add(tierMap);
        }
        return rows;
    }

    public SlotAllocation allocateSlot(String containerNo, SlotAllocator.AllocateContext ctx) {
        return slotAllocator.allocate(containerNo, ctx);
    }

    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "#containerNo")
    public boolean occupySlot(String containerNo, String slotCode, String equipmentNo) {
        YardSlot slot = slotMapper.selectOne(new LambdaQueryWrapper<YardSlot>()
                .eq(YardSlot::getSlotCode, slotCode));
        if (slot == null) throw new BusinessException("堆位不存在: " + slotCode);
        if (Boolean.TRUE.equals(slot.getOccupied())) throw new BusinessException("堆位已占用: " + slotCode);
        if (Boolean.TRUE.equals(slot.getLocked())) throw new BusinessException("堆位已锁定: " + slotCode);

        var c = containerService.getByNo(containerNo);
        slot.setOccupied(true);
        slot.setContainerNo(containerNo);
        slot.setContainerId(String.valueOf(c.getId()));
        slot.setContainerType(c.getContainerType());
        slot.setLoadStatus(c.getLoadStatus());
        slot.setShippingLineCode(c.getShippingLineCode());
        slot.setVoyageNo(c.getVoyageNo());
        slotMapper.updateById(slot);

        containerService.markInYard(containerNo, slotCode, LocalDateTime.now());
        log.info("堆位占用: container={}, slot={}", containerNo, slotCode);
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "#containerNo")
    public boolean releaseSlot(String containerNo, String slotCode) {
        YardSlot slot = slotMapper.selectOne(new LambdaQueryWrapper<YardSlot>()
                .eq(YardSlot::getSlotCode, slotCode));
        if (slot == null) throw new BusinessException("堆位不存在");
        if (!containerNo.equals(slot.getContainerNo())) {
            throw new BusinessException("箱号与堆位不匹配");
        }
        slot.setOccupied(false);
        slot.setContainerNo(null);
        slot.setContainerId(null);
        slot.setContainerType(null);
        slot.setLoadStatus(null);
        slot.setShippingLineCode(null);
        slot.setVoyageNo(null);
        slotMapper.updateById(slot);
        log.info("堆位释放: container={}, slot={}", containerNo, slotCode);
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public String createShiftOrder(String containerNo, String fromSlot, String toSlot,
                                   String reason, TaskPriorityEnum priority) {
        List<SlotAllocator.OverContainer> overs = slotAllocator.findOverContainers(fromSlot);
        String orderNo = "SH" + IdUtil.fastSimpleUUID().substring(0, 10).toUpperCase();
        ShiftOrder so = new ShiftOrder();
        so.setOrderNo(orderNo);
        so.setShiftType("SHIFT");
        so.setContainerNo(containerNo);
        var c = containerService.getByNo(containerNo);
        so.setContainerType(c.getContainerType());
        so.setLoadStatus(c.getLoadStatus());
        so.setFromSlot(fromSlot);
        so.setToSlot(toSlot);
        so.setOverCount(overs.size());
        so.setOverContainerNos(overs.stream().map(SlotAllocator.OverContainer::getContainerNo)
                .collect(Collectors.joining(",")));
        so.setStatus("PENDING");
        so.setPriority(priority != null ? String.valueOf(priority.getLevel()) : String.valueOf(TaskPriorityEnum.NORMAL.getLevel()));
        so.setReason(reason);
        so.setPlanTime(LocalDateTime.now());
        shiftOrderMapper.insert(so);
        containerService.changeStatus(containerNo, ContainerStatusEnum.SHIFTING);
        log.info("生成翻箱指令: order={}, 被压箱数={}", orderNo, overs.size());
        return orderNo;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean executeShift(String orderNo, String equipmentNo, String operator) {
        ShiftOrder so = shiftOrderMapper.selectOne(new LambdaQueryWrapper<ShiftOrder>()
                .eq(ShiftOrder::getOrderNo, orderNo));
        if (so == null) throw new BusinessException("翻箱指令不存在");
        if (!"PENDING".equals(so.getStatus())) throw new BusinessException("指令状态不允许执行");

        so.setStatus("EXECUTING");
        so.setEquipmentNo(equipmentNo);
        so.setOperator(operator);
        so.setStartTime(LocalDateTime.now());
        shiftOrderMapper.updateById(so);

        releaseSlot(so.getContainerNo(), so.getFromSlot());
        occupySlot(so.getContainerNo(), so.getToSlot(), equipmentNo);
        containerService.moveSlot(so.getContainerNo(), so.getFromSlot(), so.getToSlot(), equipmentNo);

        so.setStatus("COMPLETED");
        so.setFinishTime(LocalDateTime.now());
        shiftOrderMapper.updateById(so);

        log.info("翻箱完成: order={}, {} -> {}", orderNo, so.getFromSlot(), so.getToSlot());
        return true;
    }

    public PageResult<ShiftOrder> queryShiftOrders(String containerNo, String status,
                                                   String fromSlot, String toSlot,
                                                   Long current, Long size) {
        LambdaQueryWrapper<ShiftOrder> qw = new LambdaQueryWrapper<>();
        if (containerNo != null) qw.like(ShiftOrder::getContainerNo, containerNo);
        if (status != null) qw.eq(ShiftOrder::getStatus, status);
        if (fromSlot != null) qw.like(ShiftOrder::getFromSlot, fromSlot);
        if (toSlot != null) qw.like(ShiftOrder::getToSlot, toSlot);
        qw.orderByDesc(ShiftOrder::getCreateTime);
        Page<ShiftOrder> p = shiftOrderMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public Map<String, Object> getYardStats() {
        List<YardSlot> all = slotMapper.selectList(null);
        long total = all.size();
        long occupied = all.stream().filter(s -> Boolean.TRUE.equals(s.getOccupied())).count();
        long locked = all.stream().filter(s -> Boolean.TRUE.equals(s.getLocked())).count();
        Map<String, List<YardSlot>> byZone = all.stream()
                .collect(Collectors.groupingBy(YardSlot::getZoneCode));
        List<Map<String, Object>> zoneStats = new ArrayList<>();
        byZone.forEach((zone, slots) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            long zOcc = slots.stream().filter(s -> Boolean.TRUE.equals(s.getOccupied())).count();
            m.put("zoneCode", zone);
            m.put("zoneType", slots.isEmpty() ? null : slots.get(0).getZoneType());
            m.put("total", slots.size());
            m.put("occupied", zOcc);
            m.put("utilization", slots.isEmpty() ? 0 : Math.round(zOcc * 10000.0 / slots.size()) / 100.0);
            zoneStats.add(m);
        });
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSlots", total);
        result.put("occupiedSlots", occupied);
        result.put("lockedSlots", locked);
        result.put("overallUtilization", total == 0 ? 0 : Math.round(occupied * 10000.0 / total) / 100.0);
        result.put("zoneStats", zoneStats);
        return result;
    }

    public YardSlot getSlot(String slotCode) {
        YardSlot s = slotMapper.selectOne(new LambdaQueryWrapper<YardSlot>()
                .eq(YardSlot::getSlotCode, slotCode));
        if (s == null) throw new BusinessException("堆位不存在");
        return s;
    }
}

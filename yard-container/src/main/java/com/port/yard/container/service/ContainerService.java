package com.port.yard.container.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.port.yard.common.enums.ContainerStatusEnum;
import com.port.yard.common.enums.LoadStatusEnum;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.common.result.PageResult;
import com.port.yard.container.dto.ContainerCreateDTO;
import com.port.yard.container.dto.ContainerQueryDTO;
import com.port.yard.container.dto.ContainerUpdateDTO;
import com.port.yard.container.entity.Container;
import com.port.yard.container.entity.ContainerTrack;
import com.port.yard.container.mapper.ContainerMapper;
import com.port.yard.container.mapper.ContainerTrackMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ContainerService {

    private final ContainerMapper containerMapper;
    private final ContainerTrackMapper trackMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long create(ContainerCreateDTO dto) {
        Long count = containerMapper.selectCount(new LambdaQueryWrapper<Container>()
                .eq(Container::getContainerNo, dto.getContainerNo()));
        if (count > 0) {
            throw new BusinessException("箱号已存在: " + dto.getContainerNo());
        }

        Container c = new Container();
        BeanUtils.copyProperties(dto, c);
        c.setContainerStatus(ContainerStatusEnum.OUT_YARD.getCode());

        if (dto.getCargoWeight() != null && dto.getTareWeight() != null) {
            c.setGrossWeight(dto.getCargoWeight().add(dto.getTareWeight()));
        }

        containerMapper.insert(c);
        saveTrack(c.getContainerNo(), "CREATE", String.valueOf(c.getId()), null, null, null);
        return c.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ContainerUpdateDTO dto) {
        Container c = containerMapper.selectById(id);
        if (c == null) throw new BusinessException("集装箱不存在");

        BeanUtils.copyProperties(dto, c);

        if (dto.getCargoWeight() != null && c.getTareWeight() != null) {
            c.setGrossWeight(dto.getCargoWeight().add(c.getTareWeight()));
        }

        containerMapper.updateById(c);
        saveTrack(c.getContainerNo(), "UPDATE", String.valueOf(id), null, null, null);
    }

    public Container getById(Long id) {
        Container c = containerMapper.selectById(id);
        if (c == null) throw new BusinessException("集装箱不存在");
        return c;
    }

    public Container getByNo(String containerNo) {
        Container c = containerMapper.selectOne(new LambdaQueryWrapper<Container>()
                .eq(Container::getContainerNo, containerNo));
        if (c == null) throw new BusinessException("箱号不存在: " + containerNo);
        return c;
    }

    public PageResult<Container> query(ContainerQueryDTO dto) {
        LambdaQueryWrapper<Container> qw = new LambdaQueryWrapper<>();
        if (dto.getContainerNo() != null) qw.like(Container::getContainerNo, dto.getContainerNo());
        if (dto.getContainerType() != null) qw.eq(Container::getContainerType, dto.getContainerType());
        if (dto.getLoadStatus() != null) qw.eq(Container::getLoadStatus, dto.getLoadStatus());
        if (dto.getContainerStatus() != null) qw.eq(Container::getContainerStatus, dto.getContainerStatus());
        if (dto.getShippingLineCode() != null) qw.eq(Container::getShippingLineCode, dto.getShippingLineCode());
        if (dto.getOwnerCode() != null) qw.eq(Container::getOwnerCode, dto.getOwnerCode());
        if (dto.getDangerousFlag() != null) qw.eq(Container::getDangerousFlag, dto.getDangerousFlag());
        if (dto.getCurrentSlot() != null) qw.like(Container::getCurrentSlot, dto.getCurrentSlot());
        if (dto.getVoyageNo() != null) qw.eq(Container::getVoyageNo, dto.getVoyageNo());
        if (Boolean.TRUE.equals(dto.getInYard())) {
            qw.in(Container::getContainerStatus,
                    ContainerStatusEnum.IN_YARD.getCode(),
                    ContainerStatusEnum.SHIFTING.getCode(),
                    ContainerStatusEnum.LOADING.getCode());
        }

        Page<Container> page = containerMapper.selectPage(Page.of(dto.getCurrent(), dto.getSize()), qw);
        return PageResult.of(page.getTotal(), page.getPages(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    @Transactional(rollbackFor = Exception.class)
    public void markInYard(String containerNo, String slot, LocalDateTime inTime) {
        Container c = getByNo(containerNo);
        c.setContainerStatus(ContainerStatusEnum.IN_YARD.getCode());
        c.setCurrentSlot(slot);
        c.setInTime(inTime != null ? inTime : LocalDateTime.now());
        containerMapper.updateById(c);
        saveTrack(containerNo, "IN_YARD", slot, null, slot, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void markOutYard(String containerNo, LocalDateTime outTime) {
        Container c = getByNo(containerNo);
        c.setContainerStatus(ContainerStatusEnum.OUT_YARD.getCode());
        String oldSlot = c.getCurrentSlot();
        c.setCurrentSlot(null);
        c.setOutTime(outTime != null ? outTime : LocalDateTime.now());
        containerMapper.updateById(c);
        saveTrack(containerNo, "OUT_YARD", null, oldSlot, null, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void moveSlot(String containerNo, String fromSlot, String toSlot, String equipmentNo) {
        Container c = getByNo(containerNo);
        c.setCurrentSlot(toSlot);
        containerMapper.updateById(c);
        saveTrack(containerNo, "SHIFT", toSlot, fromSlot, toSlot, equipmentNo);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(String containerNo, ContainerStatusEnum status) {
        Container c = getByNo(containerNo);
        c.setContainerStatus(status.getCode());
        containerMapper.updateById(c);
    }

    private void saveTrack(String containerNo, String opType, String opCode,
                           String from, String to, String equipmentNo) {
        ContainerTrack t = new ContainerTrack();
        t.setContainerNo(containerNo);
        t.setOperationType(opType);
        t.setOperationCode(opCode);
        t.setOperationTime(LocalDateTime.now());
        t.setLocationFrom(from);
        t.setLocationTo(to);
        t.setEquipmentNo(equipmentNo);
        trackMapper.insert(t);
    }

    public PageResult<ContainerTrack> queryTrack(String containerNo, Long current, Long size) {
        LambdaQueryWrapper<ContainerTrack> qw = new LambdaQueryWrapper<>();
        qw.eq(ContainerTrack::getContainerNo, containerNo)
                .orderByDesc(ContainerTrack::getOperationTime);
        Page<ContainerTrack> page = trackMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(page.getTotal(), page.getPages(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    public long countInYard(String zoneType, String containerType) {
        LambdaQueryWrapper<Container> qw = new LambdaQueryWrapper<>();
        qw.eq(Container::getContainerStatus, ContainerStatusEnum.IN_YARD.getCode());
        if (zoneType != null) {
            LoadStatusEnum ls = "HEAVY".equals(zoneType) ? LoadStatusEnum.LOADED : LoadStatusEnum.EMPTY;
            qw.eq(Container::getLoadStatus, ls.getCode());
        }
        if (containerType != null) qw.eq(Container::getContainerType, containerType);
        return containerMapper.selectCount(qw);
    }
}

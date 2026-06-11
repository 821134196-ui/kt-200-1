package com.port.yard.vessel.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.common.result.PageResult;
import com.port.yard.vessel.entity.VesselPlan;
import com.port.yard.vessel.entity.VesselVoyage;
import com.port.yard.vessel.mapper.VesselPlanMapper;
import com.port.yard.vessel.mapper.VesselVoyageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VesselService {

    private final VesselVoyageMapper voyageMapper;
    private final VesselPlanMapper planMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long createVoyage(VesselVoyage v) {
        Long cnt = voyageMapper.selectCount(new LambdaQueryWrapper<VesselVoyage>()
                .eq(VesselVoyage::getInboundVoyage, v.getInboundVoyage())
                .eq(VesselVoyage::getVesselCode, v.getVesselCode()));
        if (cnt > 0) throw new BusinessException("该航次已存在");
        if (v.getStatus() == null) v.setStatus("PLANNED");
        voyageMapper.insert(v);
        return v.getId();
    }

    public VesselVoyage getVoyage(Long id) {
        VesselVoyage v = voyageMapper.selectById(id);
        if (v == null) throw new BusinessException("航次不存在");
        return v;
    }

    public VesselVoyage getVoyageByVoyageNo(String inboundVoyage) {
        VesselVoyage v = voyageMapper.selectOne(new LambdaQueryWrapper<VesselVoyage>()
                .eq(VesselVoyage::getInboundVoyage, inboundVoyage));
        if (v == null) throw new BusinessException("航次不存在");
        return v;
    }

    public PageResult<VesselVoyage> queryVoyages(String vesselCode, String vesselName,
                                                 String lineCode, String status,
                                                 LocalDateTime etaFrom, LocalDateTime etaTo,
                                                 Long current, Long size) {
        LambdaQueryWrapper<VesselVoyage> qw = new LambdaQueryWrapper<>();
        if (vesselCode != null) qw.like(VesselVoyage::getVesselCode, vesselCode);
        if (vesselName != null) qw.like(VesselVoyage::getVesselName, vesselName);
        if (lineCode != null) qw.eq(VesselVoyage::getLineCode, lineCode);
        if (status != null) qw.eq(VesselVoyage::getStatus, status);
        if (etaFrom != null) qw.ge(VesselVoyage::getEta, etaFrom);
        if (etaTo != null) qw.le(VesselVoyage::getEta, etaTo);
        qw.orderByDesc(VesselVoyage::getEta);
        Page<VesselVoyage> p = voyageMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public List<VesselVoyage> getUpcomingCutoffs(int hours) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime limit = now.plusHours(hours);
        return voyageMapper.selectList(new LambdaQueryWrapper<VesselVoyage>()
                .isNotNull(VesselVoyage::getCutoffTime)
                .ge(VesselVoyage::getCutoffTime, now)
                .le(VesselVoyage::getCutoffTime, limit)
                .orderByAsc(VesselVoyage::getCutoffTime));
    }

    @Transactional(rollbackFor = Exception.class)
    public String createPlan(VesselPlan p) {
        p.setPlanNo("VP" + IdUtil.fastSimpleUUID().substring(0, 10).toUpperCase());
        if (p.getStatus() == null) p.setStatus("DRAFT");
        if (p.getActualCount() == null) p.setActualCount(0);
        planMapper.insert(p);
        return p.getPlanNo();
    }

    public VesselPlan getPlan(String planNo) {
        VesselPlan p = planMapper.selectOne(new LambdaQueryWrapper<VesselPlan>()
                .eq(VesselPlan::getPlanNo, planNo));
        if (p == null) throw new BusinessException("作业计划不存在");
        return p;
    }

    public PageResult<VesselPlan> queryPlans(String planType, String direction, String batchNo,
                                             String vesselCode, String status,
                                             LocalDateTime planStart, LocalDateTime planEnd,
                                             Long current, Long size) {
        LambdaQueryWrapper<VesselPlan> qw = new LambdaQueryWrapper<>();
        if (planType != null) qw.eq(VesselPlan::getPlanType, planType);
        if (direction != null) qw.eq(VesselPlan::getDirection, direction);
        if (batchNo != null) qw.like(VesselPlan::getBatchNo, batchNo);
        if (vesselCode != null) qw.like(VesselPlan::getVesselCode, vesselCode);
        if (status != null) qw.eq(VesselPlan::getStatus, status);
        if (planStart != null) qw.ge(VesselPlan::getPlanStart, planStart);
        if (planEnd != null) qw.le(VesselPlan::getPlanEnd, planEnd);
        qw.orderByDesc(VesselPlan::getCreateTime);
        Page<VesselPlan> p = planMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }
}

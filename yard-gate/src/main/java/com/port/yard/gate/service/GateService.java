package com.port.yard.gate.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.port.yard.common.annotation.DistributedLock;
import com.port.yard.common.annotation.Idempotent;
import com.port.yard.common.enums.GateDirectionEnum;
import com.port.yard.common.enums.GatePassStatusEnum;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.common.result.PageResult;
import com.port.yard.container.service.ContainerService;
import com.port.yard.gate.dto.GateAppointmentDTO;
import com.port.yard.gate.dto.GatePassCreateDTO;
import com.port.yard.gate.dto.GatePassEventDTO;
import com.port.yard.gate.entity.EirDocument;
import com.port.yard.gate.entity.GateAppointment;
import com.port.yard.gate.entity.GatePass;
import com.port.yard.gate.mapper.EirDocumentMapper;
import com.port.yard.gate.mapper.GateAppointmentMapper;
import com.port.yard.gate.mapper.GatePassMapper;
import com.port.yard.gate.statemachine.GatePassEventEnum;
import com.port.yard.gate.statemachine.GatePassStateMachine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class GateService {

    private final GatePassMapper gatePassMapper;
    private final GateAppointmentMapper appointmentMapper;
    private final EirDocumentMapper eirMapper;
    private final ContainerService containerService;

    @Idempotent(bizType = "GATE_PASS_CREATE", key = "#dto.idempotentKey", expireTime = 120)
    @Transactional(rollbackFor = Exception.class)
    public String createGatePass(GatePassCreateDTO dto) {
        GatePass exist = gatePassMapper.selectOne(new LambdaQueryWrapper<GatePass>()
                .eq(GatePass::getIdempotentKey, dto.getIdempotentKey()));
        if (exist != null) {
            log.info("闸口验放幂等命中: key={}, passNo={}", dto.getIdempotentKey(), exist.getPassNo());
            return exist.getPassNo();
        }

        if (GateDirectionEnum.OUT.getCode().equals(dto.getDirection()) && StrUtil.isBlank(dto.getAppointmentNo())) {
            throw new BusinessException("出场作业必须关联预约单号");
        }

        if (StrUtil.isNotBlank(dto.getAppointmentNo())) {
            GateAppointment apt = appointmentMapper.selectOne(new LambdaQueryWrapper<GateAppointment>()
                    .eq(GateAppointment::getAppointmentNo, dto.getAppointmentNo()));
            if (apt == null) throw new BusinessException("预约单不存在");
            if (!"VALID".equals(apt.getStatus())) throw new BusinessException("预约单状态无效: " + apt.getStatus());
            if (!dto.getDirection().equals(apt.getDirection()))
                throw new BusinessException("预约方向与验放方向不一致");
        }

        String passNo = genPassNo(dto.getDirection());
        GatePass gp = new GatePass();
        BeanUtils.copyProperties(dto, gp);
        gp.setPassNo(passNo);
        gp.setStatus(GatePassStatusEnum.PENDING.getCode());
        gp.setArrivalTime(LocalDateTime.now());
        gatePassMapper.insert(gp);

        log.info("闸口验放创建: passNo={}, direction={}, container={}",
                passNo, dto.getDirection(), dto.getContainerNo());
        return passNo;
    }

    @DistributedLock(key = "#passNo")
    @Transactional(rollbackFor = Exception.class)
    public GatePass processEvent(String passNo, GatePassEventEnum event, GatePassEventDTO dto) {
        GatePass gp = gatePassMapper.selectOne(new LambdaQueryWrapper<GatePass>()
                .eq(GatePass::getPassNo, passNo));
        if (gp == null) throw new BusinessException("验放单不存在: " + passNo);

        GatePassStatusEnum currentState = GatePassStatusEnum.valueOf(gp.getStatus());
        GatePassStateMachine sm = GatePassStateMachine.restore(passNo, currentState);
        GatePassStatusEnum newState = sm.transition(event);

        applyEventData(gp, event, dto);
        gp.setStatus(newState.getCode());
        gatePassMapper.updateById(gp);

        afterTransition(gp, event, newState);

        return gp;
    }

    private void applyEventData(GatePass gp, GatePassEventEnum event, GatePassEventDTO dto) {
        if (dto == null) return;
        switch (event) {
            case OCR_PASSED, OCR_PASSED_INSPECT, OCR_FAILED -> {
                gp.setOcrContainerNo(dto.getOcrContainerNo());
                gp.setOcrTruckPlate(dto.getOcrTruckPlate());
                if (StrUtil.isNotBlank(dto.getSealNo())) gp.setSealNo(dto.getSealNo());
                gp.setOcrTime(LocalDateTime.now());
                gp.setInspectRequired(event == GatePassEventEnum.OCR_PASSED_INSPECT);
            }
            case WEIGH_DONE, WEIGH_DONE_INSPECT, WEIGH_OVERLOAD -> {
                gp.setGrossWeight(dto.getGrossWeight());
                gp.setTareWeight(dto.getTareWeight());
                gp.setCargoWeight(dto.getCargoWeight());
                gp.setWeighbridgeNo(dto.getWeighbridgeNo());
                gp.setWeighTime(LocalDateTime.now());
                gp.setInspectRequired(event == GatePassEventEnum.WEIGH_DONE_INSPECT);
                if (event == GatePassEventEnum.WEIGH_OVERLOAD) gp.setRejectReason("超重");
            }
            case INSPECT_PASSED, INSPECT_FAILED -> {
                gp.setInspectResult(dto.getInspectResult());
                gp.setInspectRemark(dto.getInspectRemark());
                gp.setInspectTime(LocalDateTime.now());
                if (event == GatePassEventEnum.INSPECT_FAILED)
                    gp.setRejectReason(StrUtil.defaultIfBlank(dto.getRejectReason(), "查验不通过"));
            }
            case PASS_COMPLETE -> {
                gp.setPassTime(LocalDateTime.now());
                gp.setOperator(dto.getOperator());
            }
            case CANCEL -> gp.setRejectReason(dto.getRejectReason());
            default -> {}
        }
        if (StrUtil.isNotBlank(dto.getOperator())) gp.setOperator(dto.getOperator());
    }

    private void afterTransition(GatePass gp, GatePassEventEnum event, GatePassStatusEnum newState) {
        if (newState == GatePassStatusEnum.COMPLETED) {
            boolean in = GateDirectionEnum.IN.getCode().equals(gp.getDirection());
            if (StrUtil.isNotBlank(gp.getAppointmentNo())) {
                GateAppointment apt = appointmentMapper.selectOne(new LambdaQueryWrapper<GateAppointment>()
                        .eq(GateAppointment::getAppointmentNo, gp.getAppointmentNo()));
                if (apt != null) {
                    apt.setStatus(in ? "USED_IN" : "USED_OUT");
                    appointmentMapper.updateById(apt);
                }
            }
            updateEirOnPass(gp, in);
            if (!in) {
                containerService.markOutYard(gp.getContainerNo(), gp.getPassTime());
            }
        }
    }

    private void updateEirOnPass(GatePass gp, boolean in) {
        if (StrUtil.isBlank(gp.getEirNo())) {
            createOrUpdateEir(gp, in);
            return;
        }
        EirDocument eir = eirMapper.selectOne(new LambdaQueryWrapper<EirDocument>()
                .eq(EirDocument::getEirNo, gp.getEirNo()));
        if (eir == null) {
            createOrUpdateEir(gp, in);
            return;
        }
        if (in) {
            eir.setInTime(gp.getPassTime());
            eir.setGateInNo(gp.getGateNo());
            eir.setOperatorIn(gp.getOperator());
        } else {
            eir.setOutTime(gp.getPassTime());
            eir.setGateOutNo(gp.getGateNo());
            eir.setOperatorOut(gp.getOperator());
            eir.setTareWeight(gp.getTareWeight());
            eir.setCargoWeight(gp.getCargoWeight());
            eir.setGrossWeight(gp.getGrossWeight());
            eir.setStatus("COMPLETED");
        }
        eirMapper.updateById(eir);
    }

    private void createOrUpdateEir(GatePass gp, boolean in) {
        EirDocument eir = new EirDocument();
        eir.setEirNo(genEirNo());
        eir.setDirection(gp.getDirection());
        eir.setContainerNo(gp.getContainerNo());
        eir.setContainerType(gp.getContainerType());
        eir.setLoadStatus(gp.getLoadStatus());
        eir.setSealNo(gp.getSealNo());
        eir.setTruckPlate(gp.getTruckPlate());
        eir.setDriverName(gp.getDriverName());
        eir.setStatus(in ? "PARTIAL_IN" : "COMPLETED");
        if (in) {
            eir.setInTime(gp.getPassTime());
            eir.setGateInNo(gp.getGateNo());
            eir.setOperatorIn(gp.getOperator());
        } else {
            eir.setOutTime(gp.getPassTime());
            eir.setGateOutNo(gp.getGateNo());
            eir.setOperatorOut(gp.getOperator());
            eir.setTareWeight(gp.getTareWeight());
            eir.setCargoWeight(gp.getCargoWeight());
            eir.setGrossWeight(gp.getGrossWeight());
        }
        eirMapper.insert(eir);
        gp.setEirNo(eir.getEirNo());
        gatePassMapper.updateById(gp);
    }

    @Transactional(rollbackFor = Exception.class)
    public String createAppointment(GateAppointmentDTO dto) {
        String no = genAppointmentNo(dto.getDirection());
        GateAppointment apt = new GateAppointment();
        BeanUtils.copyProperties(dto, apt);
        apt.setAppointmentNo(no);
        apt.setStatus("VALID");
        if (apt.getValidFrom() == null) apt.setValidFrom(dto.getAppointmentTime().minusHours(1));
        if (apt.getValidTo() == null) apt.setValidTo(dto.getAppointmentTime().plusHours(2));
        appointmentMapper.insert(apt);
        return no;
    }

    public GateAppointment getAppointment(String no) {
        GateAppointment apt = appointmentMapper.selectOne(new LambdaQueryWrapper<GateAppointment>()
                .eq(GateAppointment::getAppointmentNo, no));
        if (apt == null) throw new BusinessException("预约单不存在");
        return apt;
    }

    public PageResult<GateAppointment> queryAppointment(String direction, String containerNo,
                                                        String truckPlate, String status,
                                                        Long current, Long size) {
        LambdaQueryWrapper<GateAppointment> qw = new LambdaQueryWrapper<>();
        if (direction != null) qw.eq(GateAppointment::getDirection, direction);
        if (containerNo != null) qw.like(GateAppointment::getContainerNo, containerNo);
        if (truckPlate != null) qw.like(GateAppointment::getTruckPlate, truckPlate);
        if (status != null) qw.eq(GateAppointment::getStatus, status);
        qw.orderByDesc(GateAppointment::getCreateTime);
        Page<GateAppointment> p = appointmentMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public GatePass getPass(String passNo) {
        GatePass gp = gatePassMapper.selectOne(new LambdaQueryWrapper<GatePass>()
                .eq(GatePass::getPassNo, passNo));
        if (gp == null) throw new BusinessException("验放单不存在");
        return gp;
    }

    public PageResult<GatePass> queryPass(String direction, String containerNo, String truckPlate,
                                          String status, String gateNo,
                                          LocalDateTime startTime, LocalDateTime endTime,
                                          Long current, Long size) {
        LambdaQueryWrapper<GatePass> qw = new LambdaQueryWrapper<>();
        if (direction != null) qw.eq(GatePass::getDirection, direction);
        if (containerNo != null) qw.like(GatePass::getContainerNo, containerNo);
        if (truckPlate != null) qw.like(GatePass::getTruckPlate, truckPlate);
        if (status != null) qw.eq(GatePass::getStatus, status);
        if (gateNo != null) qw.eq(GatePass::getGateNo, gateNo);
        if (startTime != null) qw.ge(GatePass::getArrivalTime, startTime);
        if (endTime != null) qw.le(GatePass::getArrivalTime, endTime);
        qw.orderByDesc(GatePass::getArrivalTime);
        Page<GatePass> p = gatePassMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public List<GatePassStatusEnum> getAvailableTransitions(String passNo) {
        GatePass gp = getPass(passNo);
        GatePassStateMachine sm = GatePassStateMachine.restore(passNo, GatePassStatusEnum.valueOf(gp.getStatus()));
        return sm.getAvailableStates();
    }

    public EirDocument getEir(String eirNo) {
        EirDocument e = eirMapper.selectOne(new LambdaQueryWrapper<EirDocument>()
                .eq(EirDocument::getEirNo, eirNo));
        if (e == null) throw new BusinessException("EIR不存在");
        return e;
    }

    private String genPassNo(String direction) {
        return "GP" + (GateDirectionEnum.IN.getCode().equals(direction) ? "I" : "O")
                + DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss")
                + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
    }

    private String genAppointmentNo(String direction) {
        return "APT" + (GateDirectionEnum.IN.getCode().equals(direction) ? "I" : "O")
                + DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss")
                + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
    }

    private String genEirNo() {
        return "EIR" + DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss")
                + IdUtil.fastSimpleUUID().substring(0, 4).toUpperCase();
    }
}

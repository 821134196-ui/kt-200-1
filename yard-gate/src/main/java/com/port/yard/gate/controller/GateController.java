package com.port.yard.gate.controller;

import com.port.yard.common.result.PageResult;
import com.port.yard.common.result.Result;
import com.port.yard.gate.dto.GateAppointmentDTO;
import com.port.yard.gate.dto.GatePassCreateDTO;
import com.port.yard.gate.dto.GatePassEventDTO;
import com.port.yard.gate.entity.EirDocument;
import com.port.yard.gate.entity.GateAppointment;
import com.port.yard.gate.entity.GatePass;
import com.port.yard.gate.service.GateService;
import com.port.yard.gate.statemachine.GatePassEventEnum;
import com.port.yard.common.enums.GatePassStatusEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Tag(name = "闸口验放", description = "闸口验放、预约、EIR单")
@RestController
@RequestMapping("/api/gate")
@RequiredArgsConstructor
public class GateController {

    private final GateService gateService;

    @PostMapping("/pass")
    @Operation(summary = "创建闸口验放单(支持幂等)")
    public Result<String> createGatePass(@Valid @RequestBody GatePassCreateDTO dto) {
        return Result.success(gateService.createGatePass(dto));
    }

    @PostMapping("/pass/{passNo}/event/{event}")
    @Operation(summary = "提交状态流转事件")
    public Result<GatePass> processEvent(
            @PathVariable String passNo,
            @Parameter(description = "状态事件") @PathVariable GatePassEventEnum event,
            @RequestBody(required = false) GatePassEventDTO dto) {
        return Result.success(gateService.processEvent(passNo, event, dto));
    }

    @GetMapping("/pass/{passNo}")
    @Operation(summary = "查询验放单详情")
    public Result<GatePass> getPass(@PathVariable String passNo) {
        return Result.success(gateService.getPass(passNo));
    }

    @GetMapping("/pass/{passNo}/transitions")
    @Operation(summary = "查询可流转状态")
    public Result<List<GatePassStatusEnum>> getAvailableTransitions(@PathVariable String passNo) {
        return Result.success(gateService.getAvailableTransitions(passNo));
    }

    @GetMapping("/pass")
    @Operation(summary = "分页查询验放单")
    public Result<PageResult<GatePass>> queryPass(
            @Parameter(description = "方向 IN/OUT") @RequestParam(required = false) String direction,
            @Parameter(description = "箱号") @RequestParam(required = false) String containerNo,
            @Parameter(description = "车牌") @RequestParam(required = false) String truckPlate,
            @Parameter(description = "状态") @RequestParam(required = false) String status,
            @Parameter(description = "闸口") @RequestParam(required = false) String gateNo,
            @Parameter(description = "开始时间") @RequestParam(required = false)
                @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @Parameter(description = "结束时间") @RequestParam(required = false)
                @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(gateService.queryPass(direction, containerNo, truckPlate,
                status, gateNo, startTime, endTime, current, size));
    }

    @PostMapping("/appointment")
    @Operation(summary = "创建进出场预约/提箱预约")
    public Result<String> createAppointment(@Valid @RequestBody GateAppointmentDTO dto) {
        return Result.success(gateService.createAppointment(dto));
    }

    @GetMapping("/appointment/{no}")
    @Operation(summary = "查询预约单详情")
    public Result<GateAppointment> getAppointment(@PathVariable String no) {
        return Result.success(gateService.getAppointment(no));
    }

    @GetMapping("/appointment")
    @Operation(summary = "分页查询预约单")
    public Result<PageResult<GateAppointment>> queryAppointment(
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) String containerNo,
            @RequestParam(required = false) String truckPlate,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(gateService.queryAppointment(direction, containerNo, truckPlate, status, current, size));
    }

    @GetMapping("/eir/{eirNo}")
    @Operation(summary = "查询EIR电子交接单")
    public Result<EirDocument> getEir(@PathVariable String eirNo) {
        return Result.success(gateService.getEir(eirNo));
    }
}

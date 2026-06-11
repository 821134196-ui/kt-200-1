package com.port.yard.vessel.controller;

import com.port.yard.common.result.PageResult;
import com.port.yard.common.result.Result;
import com.port.yard.vessel.entity.VesselPlan;
import com.port.yard.vessel.entity.VesselVoyage;
import com.port.yard.vessel.service.VesselService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "船期计划", description = "船期管理、集港/疏港计划、截关时间")
@RestController
@RequestMapping("/api/vessel")
@RequiredArgsConstructor
public class VesselController {

    private final VesselService vesselService;

    @PostMapping("/voyage")
    @Operation(summary = "创建船舶航次")
    public Result<Long> createVoyage(@RequestBody VesselVoyage v) {
        return Result.success(vesselService.createVoyage(v));
    }

    @GetMapping("/voyage/{id}")
    @Operation(summary = "查询航次详情")
    public Result<VesselVoyage> getVoyage(@PathVariable Long id) {
        return Result.success(vesselService.getVoyage(id));
    }

    @GetMapping("/voyage/by-voyage/{voyageNo}")
    @Operation(summary = "按进口航次号查询")
    public Result<VesselVoyage> getVoyageByNo(@PathVariable String voyageNo) {
        return Result.success(vesselService.getVoyageByVoyageNo(voyageNo));
    }

    @GetMapping("/voyages")
    @Operation(summary = "分页查询航次")
    public Result<PageResult<VesselVoyage>> queryVoyages(
            @RequestParam(required = false) String vesselCode,
            @RequestParam(required = false) String vesselName,
            @RequestParam(required = false) String lineCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime etaFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime etaTo,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(vesselService.queryVoyages(vesselCode, vesselName, lineCode,
                status, etaFrom, etaTo, current, size));
    }

    @GetMapping("/voyages/upcoming-cutoffs")
    @Operation(summary = "查询即将截关的航次")
    public Result<List<VesselVoyage>> getUpcomingCutoffs(
            @Parameter(description = "未来多少小时内") @RequestParam(defaultValue = "48") int hours) {
        return Result.success(vesselService.getUpcomingCutoffs(hours));
    }

    @PostMapping("/plan")
    @Operation(summary = "创建集港/疏港作业计划")
    public Result<String> createPlan(@RequestBody VesselPlan p) {
        return Result.success(vesselService.createPlan(p));
    }

    @GetMapping("/plan/{planNo}")
    @Operation(summary = "查询作业计划详情")
    public Result<VesselPlan> getPlan(@PathVariable String planNo) {
        return Result.success(vesselService.getPlan(planNo));
    }

    @GetMapping("/plans")
    @Operation(summary = "分页查询作业计划")
    public Result<PageResult<VesselPlan>> queryPlans(
            @RequestParam(required = false) String planType,
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String vesselCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime planStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime planEnd,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(vesselService.queryPlans(planType, direction, batchNo,
                vesselCode, status, planStart, planEnd, current, size));
    }
}

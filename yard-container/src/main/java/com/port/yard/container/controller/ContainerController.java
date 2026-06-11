package com.port.yard.container.controller;

import com.port.yard.common.result.PageResult;
import com.port.yard.common.result.Result;
import com.port.yard.container.dto.ContainerCreateDTO;
import com.port.yard.container.dto.ContainerQueryDTO;
import com.port.yard.container.dto.ContainerUpdateDTO;
import com.port.yard.container.entity.Container;
import com.port.yard.container.entity.ContainerTrack;
import com.port.yard.container.service.ContainerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "箱货档案", description = "集装箱档案管理")
@RestController
@RequestMapping("/api/container")
@RequiredArgsConstructor
public class ContainerController {

    private final ContainerService containerService;

    @PostMapping
    @Operation(summary = "新建集装箱档案")
    public Result<Long> create(@Valid @RequestBody ContainerCreateDTO dto) {
        return Result.success(containerService.create(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新集装箱档案")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ContainerUpdateDTO dto) {
        containerService.update(id, dto);
        return Result.success();
    }

    @GetMapping("/{id}")
    @Operation(summary = "按ID查询集装箱详情")
    public Result<Container> getById(@PathVariable Long id) {
        return Result.success(containerService.getById(id));
    }

    @GetMapping("/no/{containerNo}")
    @Operation(summary = "按箱号查询集装箱详情")
    public Result<Container> getByNo(@PathVariable String containerNo) {
        return Result.success(containerService.getByNo(containerNo));
    }

    @PostMapping("/query")
    @Operation(summary = "分页查询集装箱列表")
    public Result<PageResult<Container>> query(@RequestBody ContainerQueryDTO dto) {
        return Result.success(containerService.query(dto));
    }

    @GetMapping("/track/{containerNo}")
    @Operation(summary = "查询集装箱动态轨迹")
    public Result<PageResult<ContainerTrack>> queryTrack(
            @PathVariable String containerNo,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Long size) {
        return Result.success(containerService.queryTrack(containerNo, current, size));
    }

    @GetMapping("/stats/in-yard")
    @Operation(summary = "统计在堆箱量")
    public Result<Long> countInYard(
            @Parameter(description = "区域类型 HEAVY/EMPTY") @RequestParam(required = false) String zoneType,
            @Parameter(description = "箱型") @RequestParam(required = false) String containerType) {
        return Result.success(containerService.countInYard(zoneType, containerType));
    }
}

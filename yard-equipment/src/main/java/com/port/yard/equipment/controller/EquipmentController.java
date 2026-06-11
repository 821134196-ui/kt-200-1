package com.port.yard.equipment.controller;

import com.port.yard.common.result.PageResult;
import com.port.yard.common.result.Result;
import com.port.yard.equipment.entity.Equipment;
import com.port.yard.equipment.entity.EquipmentTask;
import com.port.yard.equipment.service.EquipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "设备调度", description = "龙门吊/正面吊设备管理与任务调度")
@RestController
@RequestMapping("/api/equipment")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    @PostMapping
    @Operation(summary = "创建设备档案")
    public Result<Long> createEquipment(@RequestBody Equipment e) {
        return Result.success(equipmentService.createEquipment(e));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询设备详情")
    public Result<Equipment> getEquipment(@PathVariable Long id) {
        return Result.success(equipmentService.getEquipment(id));
    }

    @GetMapping
    @Operation(summary = "分页查询设备")
    public Result<PageResult<Equipment>> queryEquipments(
            @RequestParam(required = false) String equipmentNo,
            @RequestParam(required = false) String equipmentType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String currentZone,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(equipmentService.queryEquipments(equipmentNo, equipmentType,
                status, currentZone, current, size));
    }

    @PostMapping("/task")
    @Operation(summary = "创建设备作业任务(自动分配设备)")
    public Result<EquipmentTask> createTask(@RequestBody EquipmentTask task) {
        return Result.success(equipmentService.createTask(task));
    }

    @GetMapping("/task/{taskNo}")
    @Operation(summary = "查询任务详情")
    public Result<EquipmentTask> getTask(@PathVariable String taskNo) {
        return Result.success(equipmentService.getTask(taskNo));
    }

    @GetMapping("/tasks/queue")
    @Operation(summary = "获取按优先级排序的任务队列")
    public Result<List<EquipmentTask>> getTaskQueue() {
        return Result.success(equipmentService.getTaskQueue());
    }

    @GetMapping("/tasks")
    @Operation(summary = "分页查询任务列表")
    public Result<PageResult<EquipmentTask>> queryTasks(
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String containerNo,
            @RequestParam(required = false) String equipmentNo,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(equipmentService.queryTasks(taskType, status, containerNo, equipmentNo, current, size));
    }

    @PostMapping("/task/{taskNo}/complete")
    @Operation(summary = "完成任务")
    public Result<Boolean> completeTask(
            @PathVariable String taskNo,
            @Parameter(description = "操作人") @RequestParam(required = false) String operator) {
        return Result.success(equipmentService.completeTask(taskNo, operator));
    }

    @GetMapping("/scheduler/stats")
    @Operation(summary = "调度统计面板")
    public Result<Map<String, Object>> getSchedulerStats() {
        return Result.success(equipmentService.getSchedulerStats());
    }
}

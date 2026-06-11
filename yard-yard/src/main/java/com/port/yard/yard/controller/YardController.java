package com.port.yard.yard.controller;

import com.port.yard.common.enums.TaskPriorityEnum;
import com.port.yard.common.result.PageResult;
import com.port.yard.common.result.Result;
import com.port.yard.yard.algorithm.SlotAllocation;
import com.port.yard.yard.algorithm.SlotAllocator;
import com.port.yard.yard.entity.ShiftOrder;
import com.port.yard.yard.entity.YardSlot;
import com.port.yard.yard.entity.YardZone;
import com.port.yard.yard.service.YardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "堆场堆位", description = "堆位地图、堆位分配、翻箱调度")
@RestController
@RequestMapping("/api/yard")
@RequiredArgsConstructor
public class YardController {

    private final YardService yardService;

    @PostMapping("/zone")
    @Operation(summary = "创建堆场区域(自动生成堆位)")
    public Result<Long> createZone(@RequestBody YardZone zone) {
        return Result.success(yardService.createZone(zone));
    }

    @GetMapping("/zones")
    @Operation(summary = "查询所有堆场区域")
    public Result<List<YardZone>> listZones() {
        return Result.success(yardService.listZones());
    }

    @GetMapping("/map")
    @Operation(summary = "堆场地图视图(按贝位分组)")
    public Result<List<Map<String, Object>>> getYardMap(
            @Parameter(description = "区域代码，空则全部") @RequestParam(required = false) String zoneCode) {
        return Result.success(yardService.getYardMap(zoneCode));
    }

    @GetMapping("/slot/{slotCode}")
    @Operation(summary = "查询堆位详情")
    public Result<YardSlot> getSlot(@PathVariable String slotCode) {
        return Result.success(yardService.getSlot(slotCode));
    }

    @PostMapping("/allocate/{containerNo}")
    @Operation(summary = "智能分配堆位(打分算法)")
    public Result<SlotAllocation> allocateSlot(
            @PathVariable String containerNo,
            @RequestBody(required = false) SlotAllocator.AllocateContext ctx) {
        return Result.success(yardService.allocateSlot(containerNo,
                ctx == null ? new SlotAllocator.AllocateContext() : ctx));
    }

    @PostMapping("/occupy")
    @Operation(summary = "占用堆位(进场落箱)")
    public Result<Boolean> occupySlot(
            @Parameter(description = "箱号") @RequestParam String containerNo,
            @Parameter(description = "堆位代码") @RequestParam String slotCode,
            @Parameter(description = "设备号") @RequestParam(required = false) String equipmentNo) {
        return Result.success(yardService.occupySlot(containerNo, slotCode, equipmentNo));
    }

    @PostMapping("/release")
    @Operation(summary = "释放堆位(出场提箱)")
    public Result<Boolean> releaseSlot(
            @Parameter(description = "箱号") @RequestParam String containerNo,
            @Parameter(description = "堆位代码") @RequestParam String slotCode) {
        return Result.success(yardService.releaseSlot(containerNo, slotCode));
    }

    @PostMapping("/shift-order")
    @Operation(summary = "创建翻箱搬移指令(自动识别被压箱)")
    public Result<String> createShiftOrder(
            @Parameter(description = "箱号") @RequestParam String containerNo,
            @Parameter(description = "源堆位") @RequestParam String fromSlot,
            @Parameter(description = "目标堆位") @RequestParam String toSlot,
            @Parameter(description = "翻箱原因") @RequestParam(required = false) String reason,
            @Parameter(description = "优先级") @RequestParam(required = false) TaskPriorityEnum priority) {
        return Result.success(yardService.createShiftOrder(containerNo, fromSlot, toSlot, reason, priority));
    }

    @PostMapping("/shift-order/{orderNo}/execute")
    @Operation(summary = "执行翻箱指令")
    public Result<Boolean> executeShift(
            @PathVariable String orderNo,
            @Parameter(description = "设备号") @RequestParam(required = false) String equipmentNo,
            @Parameter(description = "操作人") @RequestParam(required = false) String operator) {
        return Result.success(yardService.executeShift(orderNo, equipmentNo, operator));
    }

    @GetMapping("/shift-orders")
    @Operation(summary = "分页查询翻箱指令")
    public Result<PageResult<ShiftOrder>> queryShiftOrders(
            @RequestParam(required = false) String containerNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String fromSlot,
            @RequestParam(required = false) String toSlot,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(yardService.queryShiftOrders(containerNo, status, fromSlot, toSlot, current, size));
    }

    @GetMapping("/stats")
    @Operation(summary = "堆场利用率统计")
    public Result<Map<String, Object>> getYardStats() {
        return Result.success(yardService.getYardStats());
    }
}

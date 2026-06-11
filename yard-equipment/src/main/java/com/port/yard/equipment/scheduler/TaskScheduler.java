package com.port.yard.equipment.scheduler;

import cn.hutool.core.util.IdUtil;
import com.port.yard.common.enums.EquipmentStatusEnum;
import com.port.yard.common.enums.EquipmentTypeEnum;
import com.port.yard.common.enums.TaskPriorityEnum;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.equipment.entity.Equipment;
import com.port.yard.equipment.entity.EquipmentTask;
import com.port.yard.equipment.mapper.EquipmentMapper;
import com.port.yard.equipment.mapper.EquipmentTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskScheduler {

    private final EquipmentMapper equipmentMapper;
    private final EquipmentTaskMapper taskMapper;

    public EquipmentTask assignTask(EquipmentTask task) {
        String prefType = task.getPreferredEquipmentType();
        EquipmentTypeEnum type = prefType != null ? EquipmentTypeEnum.valueOf(prefType)
                : resolveType(task.getTaskType());
        if (type == null) throw new BusinessException("无法识别设备类型");

        List<Equipment> candidates = equipmentMapper.selectList(null).stream()
                .filter(e -> type.getCode().equals(e.getEquipmentType()))
                .filter(e -> EquipmentStatusEnum.IDLE.getCode().equals(e.getStatus()))
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            candidates = equipmentMapper.selectList(null).stream()
                    .filter(e -> type.getCode().equals(e.getEquipmentType()))
                    .filter(e -> EquipmentStatusEnum.WORKING.getCode().equals(e.getStatus()))
                    .collect(Collectors.toList());
        }
        if (candidates.isEmpty()) {
            throw new BusinessException("无可用设备: " + type.getDesc());
        }

        Equipment selected = candidates.get(0);
        task.setTaskNo("TK" + IdUtil.fastSimpleUUID().substring(0, 12).toUpperCase());
        task.setAssignedEquipment(selected.getEquipmentNo());
        task.setStatus("ASSIGNED");
        task.setAssignTime(LocalDateTime.now());
        taskMapper.insert(task);

        selected.setStatus(EquipmentStatusEnum.WORKING.getCode());
        equipmentMapper.updateById(selected);

        log.info("任务下发: task={}, type={}, 设备={}, 优先级={}",
                task.getTaskNo(), type.getDesc(), selected.getEquipmentNo(), task.getPriority());
        return task;
    }

    public List<EquipmentTask> getSortedQueue() {
        List<EquipmentTask> tasks = taskMapper.selectList(null).stream()
                .filter(t -> Arrays.asList("PENDING", "ASSIGNED").contains(t.getStatus()))
                .sorted(Comparator
                        .comparingInt(EquipmentTask::getPriority)
                        .thenComparing(EquipmentTask::getPlanTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(EquipmentTask::getCreateTime))
                .collect(Collectors.toList());
        return tasks;
    }

    public boolean completeTask(String taskNo, String operator) {
        EquipmentTask t = taskMapper.selectOne(null);
        if (t == null) return false;
        t = taskMapper.selectList(null).stream()
                .filter(x -> taskNo.equals(x.getTaskNo())).findFirst().orElse(null);
        if (t == null) throw new BusinessException("任务不存在");

        t.setStatus("COMPLETED");
        t.setFinishTime(LocalDateTime.now());
        t.setOperator(operator);
        if (t.getStartTime() != null) {
            long min = java.time.Duration.between(t.getStartTime(), t.getFinishTime()).toMinutes();
            t.setActualMinutes((int) min);
        }
        taskMapper.updateById(t);

        if (t.getAssignedEquipment() != null) {
            Equipment e = equipmentMapper.selectList(null).stream()
                    .filter(x -> t.getAssignedEquipment().equals(x.getEquipmentNo()))
                    .findFirst().orElse(null);
            if (e != null) {
                long working = taskMapper.selectCount(null);
                e.setTotalWorkingHours(e.getTotalWorkingHours() + (t.getActualMinutes() != null ? t.getActualMinutes() / 60 : 0));
                e.setStatus(EquipmentStatusEnum.IDLE.getCode());
                equipmentMapper.updateById(e);
            }
        }
        log.info("任务完成: task={}, 耗时={}分钟", taskNo, t.getActualMinutes());
        return true;
    }

    public Map<String, Object> getSchedulerStats() {
        List<EquipmentTask> all = taskMapper.selectList(null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pending", all.stream().filter(t -> "PENDING".equals(t.getStatus())).count());
        result.put("assigned", all.stream().filter(t -> "ASSIGNED".equals(t.getStatus())).count());
        result.put("working", all.stream().filter(t -> "RUNNING".equals(t.getStatus())).count());
        result.put("completed", all.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count());

        Map<String, Long> byType = all.stream()
                .filter(t -> t.getPreferredEquipmentType() != null)
                .collect(Collectors.groupingBy(EquipmentTask::getPreferredEquipmentType, Collectors.counting()));
        result.put("byEquipmentType", byType);

        Map<String, Long> byPriority = all.stream()
                .collect(Collectors.groupingBy(t -> "P" + t.getPriority(), Collectors.counting()));
        result.put("byPriority", byPriority);
        return result;
    }

    private EquipmentTypeEnum resolveType(String taskType) {
        if (taskType == null) return null;
        return switch (taskType.toUpperCase()) {
            case "LOADING", "UNLOADING" -> EquipmentTypeEnum.STS;
            case "LIFT", "DEPOSIT", "SHIFT" -> EquipmentTypeEnum.RTG;
            case "EMPTY_LIFT", "EMPTY_DEPOSIT" -> EquipmentTypeEnum.ECH;
            case "REACH" -> EquipmentTypeEnum.REACH;
            case "TRUCK" -> EquipmentTypeEnum.TT;
            default -> null;
        };
    }
}

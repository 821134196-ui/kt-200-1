package com.port.yard.equipment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.port.yard.common.exception.BusinessException;
import com.port.yard.common.result.PageResult;
import com.port.yard.equipment.entity.Equipment;
import com.port.yard.equipment.entity.EquipmentTask;
import com.port.yard.equipment.mapper.EquipmentMapper;
import com.port.yard.equipment.mapper.EquipmentTaskMapper;
import com.port.yard.equipment.scheduler.TaskScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final EquipmentMapper equipmentMapper;
    private final EquipmentTaskMapper taskMapper;
    private final TaskScheduler taskScheduler;

    @Transactional(rollbackFor = Exception.class)
    public Long createEquipment(Equipment e) {
        Long cnt = equipmentMapper.selectCount(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getEquipmentNo, e.getEquipmentNo()));
        if (cnt > 0) throw new BusinessException("设备编号已存在");
        if (e.getStatus() == null) e.setStatus("IDLE");
        equipmentMapper.insert(e);
        return e.getId();
    }

    public Equipment getEquipment(Long id) {
        Equipment e = equipmentMapper.selectById(id);
        if (e == null) throw new BusinessException("设备不存在");
        return e;
    }

    public PageResult<Equipment> queryEquipments(String equipmentNo, String equipmentType,
                                                 String status, String currentZone,
                                                 Long current, Long size) {
        LambdaQueryWrapper<Equipment> qw = new LambdaQueryWrapper<>();
        if (equipmentNo != null) qw.like(Equipment::getEquipmentNo, equipmentNo);
        if (equipmentType != null) qw.eq(Equipment::getEquipmentType, equipmentType);
        if (status != null) qw.eq(Equipment::getStatus, status);
        if (currentZone != null) qw.like(Equipment::getCurrentZone, currentZone);
        qw.orderByAsc(Equipment::getEquipmentNo);
        Page<Equipment> p = equipmentMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public EquipmentTask createTask(EquipmentTask task) {
        if (task.getPriority() == null) task.setPriority(3);
        if (task.getPlanTime() == null) task.setPlanTime(LocalDateTime.now());
        task.setStatus("PENDING");
        return taskScheduler.assignTask(task);
    }

    public EquipmentTask getTask(String taskNo) {
        EquipmentTask t = taskMapper.selectList(null).stream()
                .filter(x -> taskNo.equals(x.getTaskNo())).findFirst().orElse(null);
        if (t == null) throw new BusinessException("任务不存在");
        return t;
    }

    public List<EquipmentTask> getTaskQueue() {
        return taskScheduler.getSortedQueue();
    }

    public PageResult<EquipmentTask> queryTasks(String taskType, String status,
                                                String containerNo, String equipmentNo,
                                                Long current, Long size) {
        LambdaQueryWrapper<EquipmentTask> qw = new LambdaQueryWrapper<>();
        if (taskType != null) qw.eq(EquipmentTask::getTaskType, taskType);
        if (status != null) qw.eq(EquipmentTask::getStatus, status);
        if (containerNo != null) qw.like(EquipmentTask::getContainerNo, containerNo);
        if (equipmentNo != null) qw.eq(EquipmentTask::getAssignedEquipment, equipmentNo);
        qw.orderByDesc(EquipmentTask::getCreateTime);
        Page<EquipmentTask> p = taskMapper.selectPage(Page.of(current, size), qw);
        return PageResult.of(p.getTotal(), p.getPages(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public boolean completeTask(String taskNo, String operator) {
        return taskScheduler.completeTask(taskNo, operator);
    }

    public Map<String, Object> getSchedulerStats() {
        return taskScheduler.getSchedulerStats();
    }
}

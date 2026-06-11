package com.port.yard.container.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_container_track")
public class ContainerTrack extends BaseEntity {

    private String containerNo;

    private String operationType;

    private String operationCode;

    private LocalDateTime operationTime;

    private String locationFrom;

    private String locationTo;

    private String equipmentNo;

    private String operator;

    private String refBillNo;

    private String remark;
}

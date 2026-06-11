package com.port.yard.yard.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.port.yard.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_yard_slot")
public class YardSlot extends BaseEntity {

    private String slotCode;

    private String zoneCode;

    private String zoneType;

    private Integer bay;

    private Integer row;

    private Integer tier;

    private String containerType;

    private String loadStatus;

    private String containerNo;

    private String containerId;

    private String shippingLineCode;

    private String voyageNo;

    private Boolean occupied;

    private Boolean locked;

    private String lockReason;

    private String restrictedContainerType;

    private String restrictedLoadStatus;

    private Boolean dangerousAllowed;

    private Boolean reeferOutlet;

    private Integer maxWeight;

    private String remark;
}

package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum EquipmentStatusEnum {
    IDLE("IDLE", "空闲"),
    WORKING("WORKING", "作业中"),
    MAINTENANCE("MAINTENANCE", "维修中"),
    OFFLINE("OFFLINE", "离线");

    private final String code;
    private final String desc;

    EquipmentStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

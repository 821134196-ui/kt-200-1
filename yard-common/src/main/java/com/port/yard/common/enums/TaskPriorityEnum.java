package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum TaskPriorityEnum {
    URGENT(1, "紧急-船期截关"),
    HIGH(2, "高-预约提箱"),
    NORMAL(3, "普通-常规进场"),
    LOW(4, "低-翻箱整理");

    private final int level;
    private final String desc;

    TaskPriorityEnum(int level, String desc) {
        this.level = level;
        this.desc = desc;
    }
}

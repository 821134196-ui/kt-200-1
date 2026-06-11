package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum ContainerStatusEnum {
    IN_YARD("IN_YARD", "在堆"),
    GATE_IN_PROCESS("GATE_IN", "进场中"),
    GATE_OUT_PROCESS("GATE_OUT", "出场中"),
    LOADING("LOADING", "装船中"),
    UNLOADING("UNLOADING", "卸船中"),
    SHIFTING("SHIFTING", "翻箱搬移中"),
    OUT_YARD("OUT_YARD", "出场");

    private final String code;
    private final String desc;

    ContainerStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

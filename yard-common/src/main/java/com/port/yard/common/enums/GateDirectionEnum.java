package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum GateDirectionEnum {
    IN("IN", "进场"),
    OUT("OUT", "出场");

    private final String code;
    private final String desc;

    GateDirectionEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

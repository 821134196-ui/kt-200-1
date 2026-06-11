package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum LoadStatusEnum {
    EMPTY("EMPTY", "空箱"),
    LOADED("LOADED", "重箱");

    private final String code;
    private final String desc;

    LoadStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static LoadStatusEnum of(String code) {
        for (LoadStatusEnum s : values()) {
            if (s.code.equals(code)) return s;
        }
        return null;
    }
}

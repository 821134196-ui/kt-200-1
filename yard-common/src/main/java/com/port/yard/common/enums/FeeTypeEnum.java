package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum FeeTypeEnum {
    LOADING("LOADING", "装卸费"),
    STORAGE("STORAGE", "堆存费"),
    OVER_STORAGE("OVER_STORAGE", "超期堆存费"),
    SHIFTING("SHIFTING", "搬移费"),
    LIFTING("LIFTING", "吊箱费"),
    INSPECTION("INSPECTION", "查验费"),
    GATE("GATE", "闸口费");

    private final String code;
    private final String desc;

    FeeTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

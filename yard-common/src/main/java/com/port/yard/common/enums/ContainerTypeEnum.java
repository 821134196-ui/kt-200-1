package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum ContainerTypeEnum {
    _20GP("20GP", "20英尺普通干货箱"),
    _40GP("40GP", "40英尺普通干货箱"),
    _40HQ("40HQ", "40英尺加高箱"),
    _45HQ("45HQ", "45英尺加高箱"),
    _20RF("20RF", "20英尺冷藏箱"),
    _40RF("40RF", "40英尺冷藏箱"),
    _20OT("20OT", "20英尺开顶箱"),
    _40OT("40OT", "40英尺开顶箱"),
    _20FR("20FR", "20英尺框架箱"),
    _40FR("40FR", "40英尺框架箱");

    private final String code;
    private final String desc;

    ContainerTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ContainerTypeEnum of(String code) {
        for (ContainerTypeEnum type : values()) {
            if (type.code.equals(code)) return type;
        }
        return null;
    }

    public int getTireCount() {
        return code.startsWith("20") ? 2 : 4;
    }
}

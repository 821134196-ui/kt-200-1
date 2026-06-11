package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum YardZoneTypeEnum {
    HEAVY("HEAVY", "重箱区"),
    EMPTY("EMPTY", "空箱区"),
    REEFER("REEFER", "冷藏箱区"),
    OOG("OOG", "超限箱区"),
    DANGEROUS("DANGEROUS", "危险品箱区"),
    TEMP("TEMP", "临时堆放区");

    private final String code;
    private final String desc;

    YardZoneTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

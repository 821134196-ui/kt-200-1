package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum EquipmentTypeEnum {
    RTG("RTG", "龙门吊"),
    STS("STS", "岸桥"),
    FL("FL", "正面吊"),
    ECH("ECH", "空箱堆高机"),
    TT("TT", "集卡"),
    REACH("REACH", " Reach Stacker");

    private final String code;
    private final String desc;

    EquipmentTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

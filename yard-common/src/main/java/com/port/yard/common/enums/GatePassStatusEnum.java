package com.port.yard.common.enums;

import lombok.Getter;

@Getter
public enum GatePassStatusEnum {
    PENDING("PENDING", "待验放"),
    OCR_VERIFY("OCR_VERIFY", "OCR识别中"),
    WEIGHING("WEIGHING", "过磅中"),
    INSPECTING("INSPECTING", "查验中"),
    APPROVED("APPROVED", "已放行"),
    REJECTED("REJECTED", "已拒绝"),
    CANCELED("CANCELED", "已取消"),
    COMPLETED("COMPLETED", "已完成");

    private final String code;
    private final String desc;

    GatePassStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public boolean canTransit(GatePassStatusEnum target) {
        return switch (this) {
            case PENDING -> target == OCR_VERIFY || target == CANCELED;
            case OCR_VERIFY -> target == WEIGHING || target == INSPECTING || target == REJECTED || target == CANCELED;
            case WEIGHING -> target == INSPECTING || target == APPROVED || target == REJECTED || target == CANCELED;
            case INSPECTING -> target == APPROVED || target == REJECTED || target == CANCELED;
            case APPROVED -> target == COMPLETED;
            case REJECTED, CANCELED, COMPLETED -> false;
        };
    }
}

package com.port.yard.gate.statemachine;

import lombok.Getter;

@Getter
public enum GatePassEventEnum {
    START_OCR("START_OCR", "开始OCR识别"),
    OCR_PASSED("OCR_PASSED", "OCR通过-无需查验"),
    OCR_PASSED_INSPECT("OCR_PASSED_INSPECT", "OCR通过-需查验"),
    OCR_FAILED("OCR_FAILED", "OCR不匹配"),
    WEIGH_DONE("WEIGH_DONE", "过磅完成-正常"),
    WEIGH_DONE_INSPECT("WEIGH_DONE_INSPECT", "过磅完成-需查验"),
    WEIGH_OVERLOAD("WEIGH_OVERLOAD", "过磅超重"),
    INSPECT_PASSED("INSPECT_PASSED", "查验通过"),
    INSPECT_FAILED("INSPECT_FAILED", "查验不通过"),
    PASS_COMPLETE("PASS_COMPLETE", "车辆通过闸口"),
    CANCEL("CANCEL", "取消验放");

    private final String code;
    private final String desc;

    GatePassEventEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}

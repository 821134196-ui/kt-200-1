package com.port.yard.gate.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "闸口状态流转请求")
public class GatePassEventDTO {

    @Schema(description = "OCR识别箱号")
    private String ocrContainerNo;

    @Schema(description = "OCR识别车牌")
    private String ocrTruckPlate;

    @Schema(description = "封条号OCR")
    private String sealNo;

    @Schema(description = "过磅毛重(吨)")
    private BigDecimal grossWeight;

    @Schema(description = "过磅皮重(吨)")
    private BigDecimal tareWeight;

    @Schema(description = "过磅货重(吨)")
    private BigDecimal cargoWeight;

    @Schema(description = "地磅号")
    private String weighbridgeNo;

    @Schema(description = "是否需要查验")
    private Boolean inspectRequired;

    @Schema(description = "查验结果 PASS/FAIL")
    private String inspectResult;

    @Schema(description = "查验备注")
    private String inspectRemark;

    @Schema(description = "拒绝原因")
    private String rejectReason;

    @Schema(description = "操作人")
    private String operator;
}

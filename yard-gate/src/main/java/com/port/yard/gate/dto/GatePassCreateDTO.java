package com.port.yard.gate.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "闸口验放创建请求")
public class GatePassCreateDTO {

    @NotBlank(message = "验放单号(幂等键)不能为空")
    @Schema(description = "验放单号/幂等键，由客户端生成唯一值", required = true)
    private String idempotentKey;

    @NotBlank(message = "方向不能为空")
    @Schema(description = "方向 IN-进场 OUT-出场", example = "IN")
    private String direction;

    @NotBlank(message = "闸口号不能为空")
    @Schema(description = "闸口号", example = "GATE-01")
    private String gateNo;

    @Schema(description = "道口号", example = "LANE-01")
    private String laneNo;

    @NotBlank(message = "箱号不能为空")
    @Schema(description = "集装箱号")
    private String containerNo;

    @Schema(description = "箱型")
    private String containerType;

    @Schema(description = "空重状态 EMPTY/LOADED")
    private String loadStatus;

    @Schema(description = "车牌号(占位-车牌识别)")
    private String truckPlate;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "预约单号(出场时必填)")
    private String appointmentNo;

    @Schema(description = "封条号(占位-箱号OCR)")
    private String sealNo;

    @Schema(description = "操作人")
    private String operator;
}

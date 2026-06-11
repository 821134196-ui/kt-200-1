package com.port.yard.gate.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "闸口预约/提箱预约请求")
public class GateAppointmentDTO {

    @NotBlank(message = "方向不能为空")
    @Schema(description = "方向 IN-进场集港 OUT-出场提箱", example = "OUT")
    private String direction;

    @Schema(description = "集装箱号(提箱预约时必填)")
    private String containerNo;

    @Schema(description = "箱型")
    private String containerType;

    @Schema(description = "空重状态")
    private String loadStatus;

    @NotBlank(message = "车牌号不能为空")
    @Schema(description = "车牌号")
    private String truckPlate;

    @Schema(description = "司机姓名")
    private String driverName;

    @Schema(description = "司机电话")
    private String driverPhone;

    @Schema(description = "船公司代码")
    private String shippingLineCode;

    @Schema(description = "货主")
    private String cargoOwner;

    @Schema(description = "提单号")
    private String blNo;

    @Schema(description = "航次号")
    private String voyageNo;

    @NotNull(message = "预约时间不能为空")
    @Schema(description = "预约到闸时间")
    private LocalDateTime appointmentTime;

    @Schema(description = "有效起始")
    private LocalDateTime validFrom;

    @Schema(description = "有效截止")
    private LocalDateTime validTo;

    @Schema(description = "关联账单号,逗号分隔")
    private String billNos;

    @Schema(description = "备注")
    private String remark;
}
